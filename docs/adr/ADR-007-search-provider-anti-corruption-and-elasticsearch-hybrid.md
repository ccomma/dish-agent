# ADR-007: 检索 Provider 防腐层与 Elasticsearch 混合检索

## 状态

已接受（2026-07-30）

## 背景

Phase 6 已将长期知识检索收敛到 `dish-memory`，并形成向量、BM25、RRF、重排和动态 TopK 主链。现有实现仍有两处结构性问题：

- `VectorRetrievalChannel` 与 `Bm25RetrievalChannel` 都直接依赖 `LongTermMemoryVectorStore`，具体存储能力越过检索通道 seam 向上泄漏。
- `LongTermMemoryVectorStore` 同时承担 canonical catalog、chunk 写入、embedding、Milvus / InMemory 切换、向量检索和内存 BM25，provider 变化会迫使核心编排类原地修改。

同时，目标 Elasticsearch 环境不保证具备原生 RRF 能力或相应许可证，因此不能把 ES 原生 RRF 作为运行前提。

## 决策

### 1. 建立两个深 provider 防腐 seam

`dish-memory` 在领域检索模型与外部检索产品之间只暴露两个稳定 interface：

- `KnowledgeIndexPort`：接收已经完成 chunk 与 metadata 富化的 canonical 文档，保证稳定 ID 的幂等 upsert。
- `HybridKnowledgeRetrievalPort`：接收 provider-neutral query，返回已经完成 provider 内部融合的统一 relevance 排名。

`PortableHybridKnowledgeAdapter` 在 implementation 内部封装 Milvus / InMemory dense 检索、canonical BM25、并行和应用层 RRF；`ElasticsearchHybridKnowledgeAdapter` 在 implementation 内部封装 ES `match + knn`。调用方不需要理解 adapter 内有几个子通道。

检索编排、重排和 `MemoryReadService` 不依赖 Elasticsearch、Milvus、LangChain4j `EmbeddingStore` 或其响应 DTO。两个真实 adapter 共同证明该 seam 可替换，而不是只为未来预留一个假接口。

### 2. Elasticsearch 使用 `match + knn`，不依赖原生 RRF

当 `memory.long-term.search-provider=elasticsearch` 时：

- 同一 Elasticsearch 索引保存 chunk 文本、`dense_vector`、租户 / layer / documentType 等过滤字段和业务 metadata。
- 写入 adapter 对 canonical chunk 进行幂等 upsert。
- 查询 adapter 在一次 `_search` 请求中同时发送标准 `match` query 与顶层 `knn`，使用可配置 boost 做 Elasticsearch 原生分数组合。
- Elasticsearch hybrid adapter 通过单一 `HybridKnowledgeRetrievalPort` 结果进入后续结果组装，不再额外执行应用层 BM25 / vector 双请求，也不再次做 RRF。

### 3. 应用层 RRF 继续服务可移植双路方案

当 provider 为 `inmemory` 或 `milvus` 时：

- portable adapter 内部的 dense 与 lexical 检索并行执行，两个排名结果继续由 `RrfFusion` 融合。
- Milvus 只承担 portable implementation 内的 dense 部分；lexical 部分使用当前 canonical catalog BM25，未来可在不扩大上层 interface 的情况下替换。

这样既不要求所有 provider 支持相同的原生混合 API，也不把 ES 分数语义强行扩散到领域检索主链。

### 4. Provider 选择与降级必须显式

- `inmemory` 是本地开发和可重复单元测试 provider。
- `milvus` 与 `elasticsearch` 是外部 provider，必须通过配置显式启用。
- 外部 provider 故障不得静默永久切换为某个实例私有的内存 truth；失败由通道降级、指标和日志显式暴露。
- 是否允许临时 fallback 必须是环境级显式配置，且不能被 acceptance 描述为外部 provider 已验证。

### 5. 对外契约保持不变

`MemoryReadService`、`MemoryWriteService` 以及业务 Agent 的 `MemoryReadResult` 消费方式不变。provider seam 完全位于 `dish-memory` 内部。

### 6. 统一 relevance 语义

`HybridKnowledgeRetrievalPort` 返回的 score 表示 provider 已完成融合后的最终 relevance。`MemoryRetrievalEngine` 不得再把该值解释成 vector score 并叠加一次 keyword/vector 权重。原始 lexical / vector signal 仅作为可选解释信息，不参与第二轮隐式加权。

### 7. Elasticsearch 使用版本化物理索引与读写别名

- 物理索引按 schema version 与 generation 命名，例如 `dish-memory-long-term-v001-000001`；template v1 只匹配 `dish-memory-long-term-v001-*`。
- 应用查询只使用 `dish-memory-long-term-read`，upsert 只使用 `dish-memory-long-term-write`。
- composable index template 固定 schema、embedding model、dimension、settings 和 strict mapping；别名不由 template 自动附加，避免多个版本同时成为 write target。
- embedding model、dimension 或 analyzer 变化必须新建物理索引、重新生成 embedding，并通过 `_aliases` 原子切换；不得原地修改旧索引合同。
- 生产默认 `bootstrap-mode=validate`，本地 / 演示可以使用 `create-or-validate`，外部部署系统完全接管时可以显式 `disabled`。

精确字段、模板 JSON、权限和迁移步骤以 `docs/technical/elasticsearch-long-term-index-contract.md` 为唯一执行契约。

## Elasticsearch 索引最小契约

每个 chunk 至少包含：

- `entryId`：稳定幂等 ID
- `tenantId`、`sessionId`
- `memoryLayer`、`memoryType`、顶层 `documentType`
- `content`：`text`，用于原生 BM25
- `embedding`：`dense_vector`，维度必须与 embedding model 一致
- `metadata`
- `traceId`、`createdAt`、`sequence`
- `schemaVersion`、`embeddingModel`、`embeddingDimension`

租户、memory layer 与结构化 metadata 过滤必须同时应用于 `match` 和 `knn`，不能只做最终 post-filter。

## 替代方案

### Elasticsearch 原生 RRF

能够减少应用层融合代码，但目标环境的版本和许可证不稳定，不能作为 Phase 6 的强依赖，因此不采用。

### 所有 provider 都暴露一个统一 `EmbeddingStore`

interface 看似统一，但会丢失 Elasticsearch lexical / hybrid 能力，并把 LangChain4j 抽象变成项目领域 seam，不采用。

### Elasticsearch BM25 + Milvus kNN 固定双库

可发挥各自专长，但会立即引入双写一致性、回放和运维成本。保留为可组合部署方式，不作为默认实现。

## 后果

- provider 替换集中在 adapter，提升 locality；检索编排获得更小、更稳定的 interface 和更高 leverage。
- ES 模式使用一次 `match + knn` 请求；Milvus / InMemory 模式继续使用应用层 RRF。
- 长期知识的最终 relevance 在 adapter 内形成，修复融合分数被当作 vector score 二次加权的问题。
- 需要新增 Elasticsearch 索引初始化、请求映射、响应映射、配置和测试。
- ES 的 boost、`k`、`num_candidates` 需要通过真实 query-set 调优，不能把本地 smoke 数值当成生产结论。
- 需要维护 template、read / write alias 与 schema migration；由此换取 embedding / analyzer 升级时的无停机切换和快速回滚。
