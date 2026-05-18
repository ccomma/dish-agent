# PRD: Phase 3 — 双层记忆与召回基础

> 历史重建说明：本文件根据 `dish-memory` 代码、现存技术文档、测试与路线图反推得到。它描述的是 Phase 3 实际建立的最小记忆与召回基础，而不是之后扩写出来的完整长期记忆蓝图。

## 为什么当时做

经过 Phase 1 和 Phase 2 后，系统已经能路由、规划、审批，但仍有明显短板：

- 执行链对“刚才发生过什么”缺少统一记忆入口
- 餐饮知识和业务经验无法以统一检索方式复用
- Gateway 的 preview 和后续控制面缺少 memory hit 证据
- 菜品问答链需要比单次 prompt 更多的上下文承接

因此 Phase 3 的任务不是一步到位做完整用户画像平台，而是先把短期记忆、时间线写入、长期知识向量检索和召回解释底座建立起来。

## 主要使用方

### 直接使用方

- Gateway preview / orchestration 流程
- `dish-agent-dish` 的知识问答链路
- 后续需要读取 execution summary、approval 票据、长期知识的服务

### 非目标使用方

- 完整用户画像、偏好演化和跨品牌共享记忆
- 多路检索融合与重排治理

## 问题陈述

Phase 3 主要解决：

1. 业务执行摘要、审批票据、会话事实如何写入可检索记忆层
2. 长期知识如何以统一向量检索方式提供给上层调用方
3. 检索结果如何附带解释，便于排障和后续治理
4. 为什么要先建立“记忆读写 Dubbo 契约”，而不是让 Agent 直接摸 Redis / Milvus

## 阶段目标

1. 建立 `MemoryReadService`、`MemoryWriteService`、`MemoryTimelineService` 三类契约
2. 建立时间线式短期记忆写入与按层读取能力
3. 建立长期知识向量存储，以及跨短期/长期层的候选聚合与统一打分逻辑
4. 为 preview / control plane 提供 memory hit 证据
5. 让记忆和检索能力统一收口到 `dish-memory`

## 范围外

- Phase 6 级别的多路召回、RRF、重排、动态 TopK
- 完整用户画像、跨品牌共享和图谱增强
- 执行图持久化与 replay
- 平台级观测与质量评测体系

## 成功标准

历史 Phase 3 的可验证退出结果包括：

- 记忆写服务可写入短期会话摘要和长期知识
- 记忆读服务可按层读取并返回命中解释
- 时间线服务可按类型、层级和元数据查询历史条目
- 长期知识预热与向量检索可工作
- Preview / 控制面能消费 memory hit 信息

## 产品需求

### R1. 统一记忆读写入口

- 记忆读写与时间线查询必须通过 `dish-control-api` 暴露稳定契约
- Agent 不直接访问 Redis / Milvus

### R2. 短期与长期基础分层

- 系统至少要支持：
  - 面向 session 的短期记忆 / 时间线
  - 面向长期知识的向量检索
- 各层数据需要在检索结果中保留 layer 标识

### R3. 召回解释

- 检索结果必须附带可读解释
- 至少能够解释：
  - 来自哪一层
  - 来自哪个存储源
  - keyword / vector / recency 等基础得分构成

### R4. 长期知识预热

- 长期知识文档必须支持预热入库
- 检索时可按 query 返回长期知识片段

### R5. 兼容控制面与业务链

- 控制面 preview 可读取 memory hit
- 业务问答链能消费长期知识检索结果

## 代码与文档对齐证据

- `dish-control-api/src/main/java/.../memory/`
- `dish-memory/src/main/java/com/example/dish/memory/service/impl/MemoryReadServiceImpl.java`
- `dish-memory/src/main/java/com/example/dish/memory/service/impl/MemoryWriteServiceImpl.java`
- `dish-memory/src/main/java/com/example/dish/memory/service/impl/MemoryTimelineServiceImpl.java`
- `dish-memory/src/main/java/com/example/dish/memory/retrieval/MemoryRetrievalEngine.java`
- `dish-memory/src/main/java/com/example/dish/memory/storage/LongTermMemoryVectorStore.java`
- `docs/technical/phase-03-memory-retrieval-foundation-technical-design.md`

## 留给后续阶段的问题

- 当前召回仍偏“单路向量 + 跨层候选聚合”，还不足以支撑更复杂 query
- 记忆与检索已统一进 `dish-memory`，但执行过程本身还没有 runtime/replay 基础
- 召回解释和 memory hit 已可读，但全链路可观测仍未建立
