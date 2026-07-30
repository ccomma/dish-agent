package com.example.dish.memory.storage;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryWriteRequest;
import com.example.dish.memory.ingestion.KnowledgeChunker;
import com.example.dish.memory.model.LongTermMemoryDocument;
import com.example.dish.memory.model.LongTermMemoryHit;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.filter.Filter;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

/**
 * 长期记忆向量存储。
 * 这里统一封装长期知识的文档落库、向量检索、Milvus/InMemory 切换和故障回放，
 * 让上层服务只关心“写入长期知识”和“按语义召回长期知识”两个动作。
 */
@Service
public class LongTermMemoryVectorStore {

    private static final Logger log = LoggerFactory.getLogger(LongTermMemoryVectorStore.class);
    private static final String GLOBAL_TENANT = "GLOBAL";

    private final Map<String, LongTermMemoryDocument> catalog = new ConcurrentHashMap<>();
    private final AtomicBoolean initialized = new AtomicBoolean(false);
    private final KnowledgeChunker knowledgeChunker = new KnowledgeChunker();

    @Resource
    private LongTermMemoryDocumentAssembler documentAssembler;
    @Resource
    private LongTermMemoryProviderRuntime providerRuntime;

    @PostConstruct
    void init() {
        ensureReady();
    }

    @Value("${memory.retrieval.vector-dim:128}")
    private int vectorDim = 128;

    @Value("${memory.long-term.dense-provider:${memory.long-term.provider:inmemory}}")
    private String provider = "inmemory";

    @Value("${memory.long-term.embedding-provider:hash}")
    private String embeddingProvider = "hash";

    @Value("${memory.long-term.min-score:0.12}")
    private double minScore = 0.12;

    @Value("${memory.long-term.fallback-to-inmemory-enabled:false}")
    private boolean fallbackToInMemoryEnabled = false;

    @Value("${memory.long-term.milvus.host:${MILVUS_HOST:localhost}}")
    private String milvusHost = "localhost";

    @Value("${memory.long-term.milvus.port:${MILVUS_PORT:19530}}")
    private int milvusPort = 19530;

    @Value("${memory.long-term.milvus.collection:dish_memory_long_term}")
    private String milvusCollection = "dish_memory_long_term";

    @Value("${memory.long-term.openai.api-key:${OPENAI_API_KEY:}}")
    private String openAiApiKey = "";

    @Value("${memory.long-term.openai.base-url:${OPENAI_BASE_URL:https://api.openai.com/v1}}")
    private String openAiBaseUrl = "https://api.openai.com/v1";

    @Value("${memory.long-term.openai.model:text-embedding-3-small}")
    private String openAiModel = "text-embedding-3-small";

    public void index(MemoryWriteRequest request) {
        // 1. 只处理长期知识层写入，其他记忆层由时间线存储负责。
        if (request == null || request.memoryLayer() != MemoryLayer.LONG_TERM_KNOWLEDGE) {
            return;
        }

        // 2. 按统一领域规则切分并富化，确保 bootstrap 与业务写入共享同一份索引语料契约。
        for (MemoryWriteRequest chunk : knowledgeChunker.chunk(request)) {
            LongTermMemoryDocument document = documentAssembler.toDocument(chunk);
            catalog.put(document.id(), document);

            try {
                // 3. 将文档内容和元数据写入当前向量库。
                addDocumentToStore(document);
            } catch (Exception ex) {
                handleProviderFailure("index", document.id(), ex);
                addDocumentToStore(document);
            }
        }
    }

    /**
     * 写入已经完成领域切分和标准化的长期知识文档。
     */
    public void upsert(List<LongTermMemoryDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }
        for (LongTermMemoryDocument document : documents) {
            if (document == null || document.memoryLayer() != MemoryLayer.LONG_TERM_KNOWLEDGE) {
                continue;
            }
            catalog.put(document.id(), document);
            try {
                addDocumentToStore(document);
            } catch (Exception ex) {
                handleProviderFailure("upsert", document.id(), ex);
                addDocumentToStore(document);
            }
        }
    }

    public List<LongTermMemoryHit> search(String tenantId, String query, int limit) {
        // 1. 空查询不触发向量检索。
        if (StringUtils.isBlank(query)) {
            return List.of();
        }

        try {
            // 3. 将向量库命中转换为长期记忆召回结果。
            return searchHits(tenantId, query, limit);
        } catch (Exception ex) {
            // 4. 只有显式开启演示降级时才切换本地内存，生产配置默认快速失败以避免形成分裂真相。
            handleProviderFailure("search", tenantId, ex);
            return search(tenantId, query, limit);
        }
    }

    /**
     * 在 canonical 长期知识目录上执行内存 BM25 召回。
     *
     * <p>该实现是 Elasticsearch provider 尚未通过部署与测试决策门前的阶段性 sparse 通道，
     * 只依赖与向量索引一致的文档目录，不额外引入第二套知识写入链。</p>
     */
    public List<LongTermMemoryHit> searchByKeyword(String tenantId, String query, int limit) {
        if (StringUtils.isBlank(query) || limit <= 0) {
            return List.of();
        }

        // 1. 从共享 catalog 筛选当前租户和全局长期知识，保持与向量通道一致的可见范围。
        List<LongTermMemoryDocument> documents = catalog.values().stream()
                .filter(document -> document.memoryLayer() == MemoryLayer.LONG_TERM_KNOWLEDGE)
                .filter(document -> StringUtils.isBlank(tenantId)
                        || GLOBAL_TENANT.equals(document.tenantId())
                        || tenantId.equals(document.tenantId()))
                .toList();
        List<String> queryTerms = tokenize(query);
        if (documents.isEmpty() || queryTerms.isEmpty()) {
            return List.of();
        }

        // 2. 预计算文档长度和 query term 的 document frequency，供 BM25 统一打分使用。
        Map<String, List<String>> documentTokens = new HashMap<>();
        Map<String, Integer> documentFrequency = new HashMap<>();
        double averageLength = 0.0;
        for (LongTermMemoryDocument document : documents) {
            List<String> tokens = tokenize(document.content());
            documentTokens.put(document.id(), tokens);
            averageLength += tokens.size();
            Set<String> uniqueTokens = Set.copyOf(tokens);
            for (String term : queryTerms) {
                if (uniqueTokens.contains(term)) {
                    documentFrequency.merge(term, 1, Integer::sum);
                }
            }
        }
        final double averageDocumentLength = Math.max(averageLength / documents.size(), 1.0);

        // 3. 仅返回覆盖全部 query term 的候选，避免中文单字重合造成无关文档进入 sparse 结果。
        return documents.stream()
                .filter(document -> coversAllTerms(documentTokens.get(document.id()), queryTerms))
                .map(document -> Map.entry(document, bm25Score(
                        documentTokens.get(document.id()), queryTerms, documentFrequency, documents.size(), averageDocumentLength)))
                .sorted(Map.Entry.<LongTermMemoryDocument, Double>comparingByValue(Comparator.reverseOrder()))
                .limit(limit)
                .map(entry -> toKeywordHit(entry.getKey(), entry.getValue()))
                .toList();
    }

    public String source() {
        return providerRuntime.source(milvusCollection);
    }

    public void clearForTest() {
        catalog.clear();
        providerRuntime.clear();
        initialized.set(false);
    }

    private Filter buildFilter(String tenantId) {
        // 1. 长期库固定只检索 LONG_TERM_KNOWLEDGE，避免混入短期时间线数据。
        Filter layer = metadataKey("memoryLayer").isEqualTo(MemoryLayer.LONG_TERM_KNOWLEDGE.name());
        if (StringUtils.isBlank(tenantId)) {
            return layer;
        }
        // 2. 有租户上下文时，同时放行当前租户和 GLOBAL 预热知识。
        Filter tenant = metadataKey("tenantId").isEqualTo(tenantId)
                .or(metadataKey("tenantId").isEqualTo(GLOBAL_TENANT));
        return layer.and(tenant);
    }

    private void ensureReady() {
        if (initialized.compareAndSet(false, true)) {
            // 1. 首次使用时按配置初始化 embedding 模型和底层向量库。
            providerRuntime.initialize(
                    provider,
                    embeddingProvider,
                    openAiApiKey,
                    openAiBaseUrl,
                    openAiModel,
                    vectorDim,
                    milvusHost,
                    milvusPort,
                    milvusCollection
            );
            // 2. 再把内存 catalog 回放到当前 store，保证切换 provider 后仍能查到已写入知识。
            replayCatalog();
        }
    }

    private void fallbackToInMemoryStore() {
        // 1. 故障时强制切到本地内存向量库，避免反复打爆外部依赖。
        provider = "inmemory";
        providerRuntime.fallbackToInMemoryStore();
        // 2. 把已有 catalog 全量回放到 fallback store，保证当前进程内已经写入的知识仍可检索。
        replayCatalog();
    }

    private void handleProviderFailure(String operation, String target, Exception cause) {
        if (!fallbackToInMemoryEnabled || "inmemory".equalsIgnoreCase(provider)) {
            throw new IllegalStateException("long-term provider " + operation + " failed: provider="
                    + provider + ", target=" + target, cause);
        }
        log.warn("long-term provider failed, explicit fallback to in-memory: operation={}, target={}, provider={}, message={}",
                operation, target, provider, cause.getMessage());
        fallbackToInMemoryStore();
    }

    private void addDocumentToStore(LongTermMemoryDocument document) {
        Embedding embedding = providerRuntime.embeddingModel().embed(document.content()).content();
        TextSegment segment = TextSegment.from(document.content(), Metadata.from(document.metadata()));
        providerRuntime.embeddingStore().addAll(List.of(document.id()), List.of(embedding), List.of(segment));
    }

    private List<LongTermMemoryHit> searchHits(String tenantId, String query, int limit) {
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(providerRuntime.embeddingModel().embed(query).content())
                .maxResults(Math.max(limit, 5))
                .minScore(minScore)
                .filter(buildFilter(tenantId))
                .build();
        return providerRuntime.embeddingStore().search(request).matches().stream()
                .map(match -> documentAssembler.toHit(match, catalog, source()))
                .filter(Objects::nonNull)
                .limit(Math.max(limit, 5))
                .toList();
    }

    private double bm25Score(List<String> documentTokens,
                             List<String> queryTerms,
                             Map<String, Integer> documentFrequency,
                             int documentCount,
                             double averageLength) {
        final double k1 = 1.2;
        final double b = 0.75;
        Map<String, Integer> termFrequency = new HashMap<>();
        for (String token : documentTokens) {
            termFrequency.merge(token, 1, Integer::sum);
        }

        double score = 0.0;
        for (String term : queryTerms) {
            int frequency = termFrequency.getOrDefault(term, 0);
            int frequencyInDocuments = documentFrequency.getOrDefault(term, 0);
            double inverseDocumentFrequency = Math.log(1.0
                    + (documentCount - frequencyInDocuments + 0.5) / (frequencyInDocuments + 0.5));
            double normalization = frequency + k1 * (1.0 - b + b * documentTokens.size() / averageLength);
            score += inverseDocumentFrequency * frequency * (k1 + 1.0) / normalization;
        }
        return score;
    }

    private boolean coversAllTerms(List<String> documentTokens, List<String> queryTerms) {
        return documentTokens != null && documentTokens.containsAll(queryTerms);
    }

    private LongTermMemoryHit toKeywordHit(LongTermMemoryDocument document, double score) {
        return new LongTermMemoryHit(
                document.id(),
                document.memoryType(),
                document.memoryLayer(),
                document.content(),
                document.metadata(),
                document.traceId(),
                document.createdAt(),
                document.sequence(),
                "inmemory-bm25",
                score
        );
    }

    private List<String> tokenize(String text) {
        if (StringUtils.isBlank(text)) {
            return List.of();
        }
        Set<String> tokens = new LinkedHashSet<>();
        StringBuilder word = new StringBuilder();
        text.toLowerCase(Locale.ROOT).codePoints().forEach(codePoint -> {
            if (Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN) {
                if (!word.isEmpty()) {
                    tokens.add(word.toString());
                    word.setLength(0);
                }
                tokens.add(new String(Character.toChars(codePoint)));
            } else if (Character.isLetterOrDigit(codePoint)) {
                word.appendCodePoint(codePoint);
            } else if (!word.isEmpty()) {
                tokens.add(word.toString());
                word.setLength(0);
            }
        });
        if (!word.isEmpty()) {
            tokens.add(word.toString());
        }
        return List.copyOf(tokens);
    }

    private void replayCatalog() {
        if (!providerRuntime.ready() || catalog.isEmpty()) {
            return;
        }
        // 1. 先把 catalog 中的文档重新计算 embedding，构造一批待回放向量。
        List<String> ids = new ArrayList<>();
        List<Embedding> embeddings = new ArrayList<>();
        List<TextSegment> segments = new ArrayList<>();
        for (LongTermMemoryDocument document : catalog.values()) {
            ids.add(document.id());
            embeddings.add(providerRuntime.embeddingModel().embed(document.content()).content());
            segments.add(TextSegment.from(document.content(), Metadata.from(document.metadata())));
        }
        // 2. 一次性批量写回当前 store，减少 provider 切换时的重复调用成本。
        providerRuntime.embeddingStore().addAll(ids, embeddings, segments);
    }

}
