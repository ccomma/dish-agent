# PRD: Phase 6 — RAG 2.0 多路召回与智能检索

## 为什么现在做

当前检索链路以“单路向量召回 + 单一重排”为主，已经不足以支撑 `dish-agent` 下一阶段的质量目标：

- 精确菜名、食材名、政策条款等 query 仍被迫走语义向量主路径
- 多跳或复杂 query 的召回质量不稳定
- 检索结果质量与延迟成本缺少更细粒度的调度空间

Phase 6 的任务不是直接做 Agentic RAG，而是先把未来会复用的检索底座补齐。

同时，当前代码里仍存在两条并行的检索主线：

- `dish-memory` 持有控制面和记忆检索底座
- `dish-agent-dish` 仍持有本地 `EmbeddingStore` 驱动的业务 RAG 检索路径

除此之外，当前知识预热 / 入库链也存在双轨：

- `dish-agent-dish` 仍通过本地 `rag/knowledge/*.md` + `RagKnowledgeLoader` 预热业务知识
- `dish-memory` 已通过 `memory/knowledge/*.md` + 长期知识 bootstrap 维护共享检索底座

如果不先收敛 ownership，Phase 6 很容易变成“底座升级了一套，但代表性业务链没有真正切到新底座，知识生命周期也仍然分裂”。

## 用户

### 主要使用方

- `dish-agent-dish` 等依赖餐饮知识检索的调用链
- 负责 `dish-memory` 检索质量的研发与运维人员

### 非目标使用方

- `dish-agent-chat` 这类不依赖垂直知识检索的闲聊路径

## 问题陈述

系统当前缺少：

1. 精确匹配与语义匹配并行存在的召回体系
2. 召回结果的层次化排序与裁剪能力
3. 与餐饮语料特征对齐的 chunk / metadata 策略
4. 可支撑后续更复杂检索决策层的基础设施

## 阶段目标

1. 建立双路召回基础设施：向量 + BM25
2. 用 RRF 实现稳定融合，并保留单路故障降级能力
3. 建立粗排 + 精排 + 动态 TopK 的质量控制链路
4. 让知识切分和索引富化具备领域感知能力
5. 收敛检索 ownership：由 `dish-memory` 成为餐饮知识检索的统一底座，业务 Agent 只保留调用和上下文消费职责
6. 为性能和成本目标增加缓存与索引优化手段
7. 收敛知识 ingestion ownership：让共享检索底座拥有可检索语料的 canonical 写入契约与 bootstrap / 导入路径

## 范围外

- Agentic RAG 三层自主策略路由
- GraphRAG / 知识图谱
- 多模态检索
- 跨 Agent 的共享检索治理机制

## 成功标准

以下指标当前统一按“Phase 6 目标假设”管理，而不是已确认的既有事实。进入实现时必须同步建立评测样本、采样命令和记录口径；若基线测量结果与下表不一致，应先回写文档再继续实现。

| 指标 | 当前基线 | Phase 6 目标 |
|------|---------|-------------|
| Recall@5 | 待用固定评测集测量 | >95% 或较 Phase 6 基线显著提升 |
| MRR | 待用固定评测集测量 | >0.85 或较 Phase 6 基线显著提升 |
| NDCG@5 | 待用固定评测集测量 | >0.82 或较 Phase 6 基线显著提升 |
| 检索 P95 | 待用主链路采样 | 在双路 + 重排开启后仍满足可接受延迟预算，并优于未优化实现 |
| Faithfulness | 待用固定问答集采样 | >0.90 或较 Phase 6 基线显著提升 |

## 产品需求

### R1. 双路召回

- 系统必须支持至少两种可编排召回通道
- 第一批通道为向量检索与 BM25 检索
- 单一通道异常时，系统必须可降级

### R2. 融合与排序

- 召回结果需要经过统一融合
- 默认融合策略采用 RRF
- 主链路需要支持粗排、精排与动态裁剪

### R3. 领域化知识处理

- 入库链路需识别不同文档类型
- 分类型 chunk 策略与元数据富化要能被检索链路消费
- 业务知识源若继续由业务模块维护，也必须通过统一 ingestion path 写入共享检索底座，而不是长期保留独立本地向量预热主链

### R4. 兼容性

- `MemoryReadService` 对外 Dubbo 契约不变
- 调用方不需要知道底层是否启用了多路召回

### R4a. Ownership 收敛

- `dish-memory` 负责多通道召回、融合、重排、动态 TopK、chunk / metadata 检索能力的统一实现
- `dish-memory` 同时负责共享检索底座的 chunk / metadata schema、知识写入入口与 bootstrap / ingestion canonical path
- `dish-agent-dish` 在本阶段结束时，不再继续拥有独立演进的“平行检索策略”或“独立知识预热主链”
- 其他业务 Agent 若未来引入垂直知识检索，也应遵循同一 ownership 边界，而不是各自演进独立主检索底座
- 若业务 Agent 暂时保留本地上下文组装或领域展示逻辑，也只能消费 `dish-memory` 提供的检索结果，而不是继续自持独立主检索底座
- `rag/knowledge/*.md` 若继续存在，只能作为业务知识源输入；它们不再代表长期独立检索底座
- `dish-agent-dish` 默认通过适配层消费 `MemoryReadResult`，不再另起第二套 retrieval DTO

### R4b. 单请求单检索真相

- 同一次请求默认只允许一个 canonical retrieval result
- `dish-memory` 负责产出统一 retrieval result，`dish-agent-dish` 负责消费该结果并完成 prompt / context assembly 与回答生成
- 若开启 reflection，可在同一主链内基于 query 扩写再次调用 `dish-memory` 重检索，但这属于 retry，而不是第二套检索真相
- Gateway 预取 memory 明确归类为 routing / preview 辅助读取，只服务控制面编排，不作为业务回答提示词的检索结果
- `dish-agent-dish` 必须针对当前业务 query 调用 `dish-memory` 获取 `LONG_TERM_KNOWLEDGE`；reflection 扩写 query 后必须再次调用同一服务，不能复用 Gateway preview

### R5. 可演进性

- Phase 6 的通道、排序与裁剪能力，要能被后续 Agentic RAG 复用
- 外部检索 provider 必须位于 `dish-memory` 内部防腐 seam 之后，调用方不感知 ES、Milvus 或 InMemory DTO
- ES 模式采用单次 `match + knn` 混合检索，不以 ES 原生 RRF 为运行前提；非 ES 双路模式继续允许应用层 RRF
- ES 必须使用版本化物理索引、独立 read / write alias 和 composable template；embedding model、dimension 或 analyzer 不兼容变化通过新索引与原子 alias 切换完成
- 外部集群默认已经由部署环境提供；应用必须支持生产 `validate`、本地 `create-or-validate` 和外部完全托管 `disabled` 三种启动策略
- 但后续阶段能力不能提前侵入当前 phase 范围

## 约束

- 技术主栈保持 Java / Spring / Dubbo 体系
- Elasticsearch 是可选的统一 lexical + vector provider，Milvus 与 InMemory 仍作为可替换 adapter
- 现有 memory 检索链路必须可回归验证

## 开放问题

- Elasticsearch 的容量预算和超过单分片规模后的 shard 调整阈值，需要基于真实生产语料与 query-set 继续评估；schema、refresh、alias 与迁移合同已在 `docs/technical/elasticsearch-long-term-index-contract.md` 固定
- Embedding 微调是否在本阶段就值得投入完整训练闭环
- Phase 6 的离线评测集如何沉淀为后续阶段可复用资产
