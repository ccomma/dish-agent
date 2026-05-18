# Phase 3 Technical Design: 双层记忆与召回基础

> 历史重建说明：本文件根据当前 `dish-memory` 代码、测试、历史技术文档与 ADR 反推而来。它只记录 Phase 3 已完成、可验证的记忆与检索基础，不把远期的完整用户画像、Central Memory Bus 或图谱增强误写成当前已落地事实。

## 设计目标与范围

Phase 3 的目标是为执行链补齐“统一记忆入口”和“基础知识检索底座”，让系统不再只依赖当次请求上下文。

本阶段负责建立：

- `MemoryReadService`
- `MemoryWriteService`
- `MemoryTimelineService`
- `LongTermMemoryVectorStore`
- 跨层候选聚合、统一打分与 retrieval explanation
- 统一记忆读写都经 `dish-memory` 暴露 Dubbo 接口

本阶段不负责：

- Phase 6 级别的多路召回、RRF 和重排治理
- 完整五层记忆的全部业务化落地
- 用户画像、跨门店记忆共享、Central Memory Bus 正式运行能力
- execution runtime 与 replay

## 相关需求映射

Phase 3 主要服务这些历史需求：

1. Preview、审批和业务链路需要能读取最近执行事实
2. 菜品与政策知识不能只靠本地 Agent 私有状态
3. 检索结果需要可解释，便于排障和后续演进
4. 记忆和知识读取必须统一收口，而不是让上层服务直接访问存储

## 架构概览

Phase 3 的主链可以概括为：

```text
business event / knowledge bootstrap
  -> MemoryWriteService
  -> timeline storage + long-term vector store

read query
  -> MemoryReadService
  -> MemoryRetrievalEngine
  -> short-term / long-term candidates
  -> ranked hits + explanation
```

职责分布：

- `dish-control-api`
  - 暴露 memory read / write / timeline 三类稳定契约
- `dish-memory/service.impl`
  - 作为 Dubbo Provider 门面
- `dish-memory/retrieval`
  - 负责跨层候选收集、统一打分和解释
- `dish-memory/storage`
  - 负责时间线存储、向量索引、长期知识存储适配

## 模块职责与边界

### `MemoryWriteServiceImpl`

负责：

- 写入短期时间线条目
- 在长期知识场景下写入 `LongTermMemoryVectorStore`

不负责：

- 检索排序逻辑
- 读取侧聚合与解释

### `MemoryReadServiceImpl`

负责：

- 接收读请求
- 调用 `MemoryRetrievalEngine`
- 返回统一 retrieval result

不负责：

- 直接拼接底层存储细节
- 直接 new 向量/存储组件

### `MemoryTimelineServiceImpl`

负责：

- 按 tenant / session / type / layer / metadata 查询时间线条目

### `MemoryRetrievalEngine`

这是 Phase 3 的关键实现之一。当前已可验证的能力包括：

- 读取短期记忆候选
- 读取长期知识候选
- 计算 keyword / vector / recency 基础分数
- 组装可解释 retrieval hit

它并不是：

- Phase 6 多通道召回总控
- 复杂 RRF / rerank / dynamic TopK 引擎

## 核心数据流与接口契约

### 写入契约

`MemoryWriteRequest` 当前已支持：

- tenant / session 归属
- memory layer
- memory type
- content
- metadata
- trace id

### 读取契约

`MemoryReadRequest` 当前已支持：

- tenant / session
- query
- layer filter
- topK
- trace id

返回结果中保留：

- snippets
- retrieval source
- hit flag
- hits（含 layer / score / explanation）

### 时间线契约

`MemoryTimelineRequest` 用于按：

- tenant
- session
- type
- layer
- metadata

读取历史条目。

## 失败模式与恢复行为

Phase 3 需要显式处理的失败模式包括：

1. 非法写请求
   - 直接拒绝，不写入无效条目
2. 长期知识条目存在但检索 query 为空或弱相关
   - 返回空或低命中结果，不伪造“知识存在所以一定相关”
3. 只命中短期层或只命中长期层
   - 返回单层命中，不要求所有层同时命中
4. timeline 条件过严无结果
   - 返回空结果，而不是回退到模糊查询

## 测试影响

这一阶段最关键的测试关注点包括：

1. 写入后能按 session 读回短期记忆
2. 读取结果排序与 limit 正确
3. timeline 能按类型、元数据、层级过滤
4. 长期知识写入后可通过 query 命中
5. retrieval result 保留 explanation
6. service impl 保持门面职责，不重新吸收存储与排序细节

现有测试锚点：

- [MemoryReadWriteServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-memory/src/test/java/com/example/dish/memory/service/impl/MemoryReadWriteServiceImplTest.java)
- [ApprovalTicketServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-memory/src/test/java/com/example/dish/memory/service/impl/ApprovalTicketServiceImplTest.java)

## Trade-off 与未选方案

### 为什么先统一进 `dish-memory`

因为如果 Agent 各自持有独立记忆与检索逻辑：

- preview 无法稳定显示 memory hit
- 后续 Phase 6 很难形成统一检索底座
- execution runtime 与 observability 很难统一引用记忆证据

### 为什么当前只记录“基础分层 + 基础检索”

虽然 ADR 和历史说明里已经存在更完整的五层记忆与用户级能力设想，但当前代码能稳定证明的交付重点仍然是：

- 短期时间线
- 长期知识向量检索
- retrieval explanation

把远期能力写成当前已交付，会破坏历史文档的可信性。

## 与后续阶段的关系

Phase 3 为后续演进提供了两条基础：

- Phase 4 可把 execution summary、approval 记录与 runtime 读写接入同一 memory 体系
- Phase 6 可在现有单路向量 + 跨层候选聚合之上演进到多路召回、RRF 与重排

更强的用户级记忆、Central Memory Bus、生命周期治理，则属于后续阶段的正式主题，而不是当前 historical fact。
