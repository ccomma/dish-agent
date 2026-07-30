# Phase 6 Technical Design: RAG 2.0

> 定位说明：本文件是当前 Phase 6 的正式 technical design。在进入实现、验证、validate 或当前 phase 相关 replanning 前，应优先以本文件作为技术契约，而不是回到旧的历史架构说明中寻找隐藏真相。

## 设计目标

本设计只覆盖 Phase 6 的检索基础设施升级，不承担 Agentic RAG、GraphRAG 或多模态阶段的详细设计。

目标是把当前检索主链路改造成：

```text
query
  -> multi-channel retrieval
  -> fusion
  -> cascade reranking
  -> dynamic top-k
  -> final retrieval context
```

## 现状与缺口

当前主链路以单路向量检索为中心，问题集中在三类：

1. 精确匹配不足：菜名、食材、政策条款等 query 无法利用关键词通道优势
2. 质量控制不足：召回后缺少统一融合和层级重排
3. 语料建模不足：菜单、菜谱、FAQ、政策文档的切分方式混在一起

除此之外，当前代码仍存在 ownership 分裂：

- `dish-memory` 已经拥有记忆检索编排能力，是控制面与共享检索底座的自然落点
- `dish-agent-dish` 仍保留本地 `EmbeddingStore` 驱动的业务 RAG 检索实现
- `dish-agent-dish` 仍通过本地 `rag/knowledge/*.md` 与 `RagKnowledgeLoader` 维护一条业务知识预热链
- 阶段开始前，Gateway 已通过 `MemoryReadService` 预取 memory，而 `dish-agent-dish` 仍另行执行本地检索，二者语义没有明确分工

如果不先明确边界，Phase 6 很容易演变成“双套检索主链 + 双套知识预热链 + 单请求双检索真相”并行维护。

## 架构范围

### 范围内

- 多通道召回抽象
- BM25 与向量双路
- RRF 融合
- 粗排 + 精排 + 动态 TopK
- 领域化 chunk 和 metadata 富化
- 缓存与向量索引优化
- 检索 provider 防腐 seam 与 Elasticsearch `match + knn` adapter
- `dish-agent-dish` 业务 RAG 主链对统一检索底座的收敛路径

### 范围外

- Query 复杂度分类器
- Agent 自主改写 query / 反思追加检索
- GraphRAG
- 跨 Agent 检索流量治理

## 主链路设计

Phase 6 规划中的 canonical retrieval chain 应明确落在 `dish-memory`：

```text
query
  -> retrieval orchestration
  -> vector / bm25 channels
  -> dedupe + RRF fusion
  -> coarse rerank
  -> fine rerank
  -> dynamic top-k
  -> retrieval result
  -> business agent context assembly
```

这条主链有两个边界约束：

1. 检索基础设施职责止于“返回统一 retrieval result”，不直接侵入业务 Agent 的提示词拼装与回答生成。
2. 业务 Agent 可以保留 query 组装和上下文消费，但不再长期拥有独立主检索路径。

### 单请求单检索真相

Phase 6 默认采用“单请求一个 canonical retrieval result”的执行语义：

1. `dish-memory` 负责产生统一 retrieval result。
2. `dish-agent-dish` 默认消费这份统一结果完成 context assembly / generation。
3. 若启用 reflection，允许在同一主链内基于 query 扩写再次调用 `dish-memory` 重检索；这属于 retry，不形成第二套 retrieval truth。
4. Gateway 侧 memory 预取固定为 routing / preview 辅助读取，只服务控制面编排，不进入业务回答提示词。
5. `dish-agent-dish` 针对当前业务 query 调用 `dish-memory` 读取 `LONG_TERM_KNOWLEDGE`；reflection 扩写 query 后再次调用同一服务，以扩写后的 query 生成新的 canonical retrieval result。

不允许继续保持“Gateway 先读一遍，业务 Agent 本地再检索一遍且两者互不约束”的状态。

## Ownership 设计

### Canonical owner

Phase 6 完成后，餐饮知识检索底座的 canonical owner 是 `dish-memory`。以下能力都应在该模块统一演进：

- 多通道召回抽象
- 融合与去重
- 粗排 / 精排 / 动态 TopK
- chunk 类型与 metadata 驱动的检索能力
- 检索缓存、索引优化与质量评测口径
- 知识写入入口与 bootstrap / ingestion canonical path

### Business-agent responsibilities

`dish-agent-dish` 与其他业务 Agent 在 Phase 6 后仍可以保留：

- query 组装
- 业务上下文拼接
- 检索结果到提示词上下文的消费
- 与生成链路强绑定的展示格式

但不应继续长期持有独立演进的主检索策略、评分链和索引选择逻辑。

### 收敛策略

Phase 6 默认采用“统一底座 + 渐进迁移”的收敛策略：

1. `dish-memory` 先成为双路召回、融合、重排、动态 TopK 的统一实现落点
2. `dish-agent-dish` 的业务 RAG 主链在本阶段内完成对统一检索底座的接入或明确迁移适配层
3. `dish-agent-dish` 当前的本地知识预热链不作为长期并行机制保留；`rag/knowledge/*.md` 若继续存在，只能作为业务知识源输入，由统一 ingestion path 吸收
4. `dish-agent-dish` 默认通过适配层消费 `MemoryReadResult`，不再为业务回答主链另起第二套 retrieval DTO
5. 若短期内仍保留本地上下文组装代码，也只能消费统一检索结果，不再维持独立检索主路径
6. 其他业务 Agent 若后续新增垂直知识检索能力，应直接接入这条统一主链，而不是复制一套本地 retrieval stack

### 1. 召回通道抽象

新增统一通道边界，使不同召回方式都能进入同一编排层。

```java
public interface RetrievalChannel {
    List<ScoredDocument> retrieve(RetrievalQuery query);
}
```

设计要求：

- 通道输出统一分数与来源信息
- 通道层不直接承担最终排序
- 通道异常要能被编排层感知并降级

### 2. 多通道编排

第一阶段支持：

- `VectorRetrievalChannel`
- `Bm25RetrievalChannel`

编排层职责：

1. 并行调用通道
2. 以单通道超时隔离慢通道，并保留其他成功通道的结果
3. 对结果去重
4. 将结果交给融合层

该编排层应位于 `dish-memory` 的检索底座内，而不是重新分散到业务 Agent 模块。

### 2a. Provider 防腐 seam

检索主链不得直接依赖 Elasticsearch、Milvus 或 LangChain4j `EmbeddingStore`。`dish-memory` 内部只定义两个深 interface：

```java
interface KnowledgeIndexPort {
    void upsert(List<LongTermMemoryDocument> documents);
}
interface HybridKnowledgeRetrievalPort {
    List<KnowledgeSearchHit> search(KnowledgeSearchQuery query);
}
```

- `PortableHybridKnowledgeAdapter` 在内部封装 InMemory / Milvus dense adapter、canonical catalog BM25、并行与应用层 RRF。
- `ElasticsearchHybridKnowledgeAdapter` 通过 write alias 批量写入、通过 read alias 执行 `match + knn`；template、物理索引和 alias 生命周期由 `ElasticsearchIndexBootstrap` 按 mode 管理或校验。
- `MemoryWriteServiceImpl` 通过 `CanonicalKnowledgeIndexService` 依赖 `KnowledgeIndexPort`，`MemoryRetrievalEngine` 只依赖 `HybridKnowledgeRetrievalPort`。
- `KnowledgeSearchQuery` / `KnowledgeSearchHit` 不包含 provider DTO；最终 score 统一表示已经融合的 relevance。

### 2b. Elasticsearch 混合检索

ES 模式不依赖原生 RRF。一次 `_search` 同时包含：

1. 标准 `match` query，使用 ES 原生 BM25。
2. 顶层 `knn`，检索 `dense_vector`。
3. 对 match 与 knn 使用可配置 boost，由 ES 对两个 `_score` 求和排序。
4. tenant、memory layer 与 metadata 约束分别进入 lexical query filter 和 kNN pre-filter。

ES hybrid adapter 已返回融合后的单一排名，因此编排器不再对其重复执行 RRF。`RrfFusion` 仅用于 InMemory / Milvus 等由多个独立 channel 形成的排名集合。

Elasticsearch 不直接暴露物理索引给应用：查询固定走 `dish-memory-long-term-read`，写入固定走 `dish-memory-long-term-write`。物理索引使用 `dish-memory-long-term-vNNN-GGGGGG` 命名，每个 schema template 只匹配自身版本，并固定 strict mapping、embedding model / dimension 和基础 settings。生产启动只校验合同，本地 / 演示可显式开启自动初始化。完整执行合同见 `docs/technical/elasticsearch-long-term-index-contract.md`。

### 2c. 评分语义

portable adapter 的 RRF score 被映射为 `KnowledgeSearchHit.relevanceScore`；ES adapter 则按本次结果的最高 combined `_score` 归一到 `[0,1]`。长期知识进入 `MemoryRetrievalEngine` 后不再被当作 `vectorScore` 重新执行 `keywordWeight * keyword + vectorWeight * score`，避免重复融合和 provider 分数量纲泄漏。

### 3. 融合策略

Phase 6 默认使用 RRF：

```text
score = Σ 1 / (k + rank_i), k = 60
```

原因：

- 不依赖不同通道分数归一化
- 对分布差异更稳健
- 初始调参成本较低

### 4. 级联重排

重排分两层：

- 粗排：使用通道分数、时效性、业务权重等轻量信号缩小候选集
- 精排：使用 cross-encoder 类 reranker 对少量候选做更精细排序

设计要求：

- 粗排与精排应解耦
- 精排只处理小规模候选集
- 若精排不可用，系统仍可回退到粗排结果

### 5. 动态 TopK

动态 TopK 根据以下因素决定最终保留数量：

- 分数断崖
- 分数分布离散程度
- query 类型预设范围
- context token budget

目标不是“永远更少”，而是避免：

- 明显无关结果被保留
- 明显相关结果因固定 K 被截断

## 语料与索引设计

### 文档类型

Phase 6 先覆盖：

- 菜单 / 菜品介绍
- 菜谱 / 制作步骤
- 食安 / 政策类文档
- FAQ

### Chunk 策略

| 类型 | 策略 | 设计意图 |
|------|------|----------|
| 菜单 | 按菜品边界切分 | 保持菜品信息完整 |
| 菜谱 | 父子文档或语义切分 | 兼顾步骤定位与上下文完整性 |
| 政策 | 按条款编号切分 | 保持规则引用精确 |
| FAQ | 一问一答 | 保持问答完整性 |

### Metadata 富化

优先支持下列餐饮领域字段：

- 菜系
- 口味 / 辣度
- 食材
- 价格区间
- 文档类型
- 适用门店 / 租户

这些 metadata 将用于：

- 召回前过滤
- 粗排附加权重
- 后续可解释性展示

### Ingestion ownership

Phase 6 需要同时明确“谁负责生成可检索语料”与“谁负责消费检索结果”：

- chunk 规则和 metadata 契约由统一检索底座定义
- 具体知识预热或导入流程可以由业务模块触发，但最终写入和检索消费契约必须与 `dish-memory` 对齐
- 若业务 Agent 仍保留本地知识预热工具，其产物也必须映射到统一的 chunk / metadata 约束
- `RagKnowledgeLoader` 只允许作为迁移期输入适配器存在，不作为 Phase 6 收尾后的长期并行知识底座
- `MemoryKnowledgeBootstrap` 继续承担平台级 / 共享知识 bootstrap 入口
- 业务知识源若仍由业务模块维护，必须通过统一 ingestion 入口写入 `dish-memory`；业务模块不再直接向本地 `EmbeddingStore` 预热主链
- Phase 6 收尾后的目标形态是“业务维护知识源 + 统一 ingestion 入口 + dish-memory canonical retrieval owner”，而不是让 `MemoryKnowledgeBootstrap` 和 `RagKnowledgeLoader` 各自维护一套长期主链

## 缓存与性能设计

### Query Embedding Cache

- 目标：避免相同 query 重复算 embedding
- 位置：检索入口之前

### Semantic Cache

- 目标：高相似 query 直接复用已验证结果
- 注意：必须有 TTL 与 freshness 约束

### 向量索引优化

- `inmemory` 用于本地开发与可重复单元测试
- `milvus` 作为独立 dense vector adapter
- `elasticsearch` 作为统一 lexical + dense vector adapter，使用 `dense_vector` approximate kNN
- embedding model、维度与索引 mapping 必须作为同一版本契约管理
- 外部 provider 失败不得静默形成实例私有的长期 memory truth

## 兼容性与降级

1. `MemoryReadService` 对外接口不变
2. `dish-agent-dish` 的统一接入默认通过适配层消费 `MemoryReadResult`
3. 非 ES 双路模式下，BM25 通道异常可退化为向量单路
4. ES hybrid 模式故障时显式返回通道降级结果并记录 provider 错误；不静默把生产 truth 切到实例内存
5. 若精排异常，系统可退化为粗排或融合结果
6. 若动态 TopK 决策失败，系统可退化为固定 K
7. 若业务 Agent 迁移尚未完全结束，应通过适配层消费统一检索结果，而不是长期保留平行主检索链

## 测试与验证关注点

1. 检索质量回归：Recall@K、MRR、NDCG
2. 链路延迟：双路、重排、缓存开启后的 P95
3. 兼容性：现有调用方行为不崩
4. 故障降级：ES 不可用、精排不可用、缓存不可用时的回退
5. ownership 回归：不再同时保留“双套检索主链”“双套知识预热主链”或“单请求双检索真相”

## 与后续阶段的关系

Phase 6 只提供基础设施，不定义未来策略层实现。后续 `Agentic RAG` 可以复用：

- 多通道召回
- 融合层
- 级联重排
- 动态 TopK
- 领域化 metadata

但 Query 路由、自反思、追加检索等能力，仍属于后续阶段文档管理范围，不在本设计中展开。
