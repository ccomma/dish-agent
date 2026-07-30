package com.example.dish.memory.retrieval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

/**
 * 召回通道编排器。
 *
 * <p>该类并行调用已注册的通道，以单通道超时隔离慢调用，
 * 并将可用候选交给统一融合与排序流水线。</p>
 */
@Component
public class RetrievalChannelOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(RetrievalChannelOrchestrator.class);

    private final List<RetrievalChannel> retrievalChannels;
    private final RrfFusion rrfFusion;
    private final RetrievalResultPipeline retrievalResultPipeline;
    private final long channelTimeoutMillis;

    @Autowired
    public RetrievalChannelOrchestrator(List<RetrievalChannel> retrievalChannels,
                                        RrfFusion rrfFusion,
                                        RetrievalResultPipeline retrievalResultPipeline,
                                        @Value("${memory.retrieval.channel-timeout-ms:500}") long channelTimeoutMillis) {
        this.retrievalChannels = List.copyOf(retrievalChannels);
        this.rrfFusion = rrfFusion;
        this.retrievalResultPipeline = retrievalResultPipeline;
        this.channelTimeoutMillis = channelTimeoutMillis;
    }

    public RetrievalChannelOrchestrator(List<RetrievalChannel> retrievalChannels) {
        this(retrievalChannels,
                new RrfFusion(),
                new RetrievalResultPipeline(new CoarseReranker(), new NoopFineReranker(), new DynamicTopKSelector()),
                500);
    }

    public List<ScoredDocument> retrieve(RetrievalQuery query) {
        // 1. 先启动全部通道，避免慢通道串行阻塞后续可用通道。
        List<ChannelInvocation> invocations = retrievalChannels.stream()
                .map(channel -> new ChannelInvocation(channel,
                        CompletableFuture.supplyAsync(() -> channel.retrieve(query))
                                .orTimeout(channelTimeoutMillis, TimeUnit.MILLISECONDS)))
                .toList();

        List<List<ScoredDocument>> channelResults = new ArrayList<>();
        for (ChannelInvocation invocation : invocations) {
            try {
                // 2. 单通道超时或异常只影响自身，其余结果仍可继续融合。
                List<ScoredDocument> channelDocuments = invocation.future().join();
                if (channelDocuments != null) {
                    channelResults.add(filterByMetadata(channelDocuments, query.metadataFilters()));
                }
            } catch (CompletionException ex) {
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                String failure = cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
                log.warn("retrieval channel failed and was skipped: channel={}, message={}",
                        invocation.channel().getClass().getSimpleName(), failure);
            }
        }
        // 3. 使用 RRF 基于通道排名融合候选，避免不同通道原始分数量纲相互干扰。
        return retrievalResultPipeline.process(query, rrfFusion.fuse(channelResults));
    }

    private record ChannelInvocation(RetrievalChannel channel,
                                     CompletableFuture<List<ScoredDocument>> future) {
    }

    private List<ScoredDocument> filterByMetadata(List<ScoredDocument> documents, java.util.Map<String, String> filters) {
        if (filters == null || filters.isEmpty()) {
            return documents;
        }
        return documents.stream()
                .filter(document -> document.entry().metadata() != null)
                .filter(document -> filters.entrySet().stream()
                        .allMatch(filter -> filter.getValue().equals(String.valueOf(document.entry().metadata().get(filter.getKey())))))
                .toList();
    }
}
