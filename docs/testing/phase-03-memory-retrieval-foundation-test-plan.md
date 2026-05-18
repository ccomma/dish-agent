# Phase 3 Test Plan: 双层记忆与召回基础

> 历史重建说明：本测试计划依据 `dish-memory` 当前实现和现存单测反推。它的重点是验证“记忆读写与基础检索底座已经成立”，而不是事后把未来 Phase 6 的复杂检索要求提前写进历史阶段。

## 测试目标

验证 Phase 3 在四个方面成立：

1. 记忆写入能够覆盖短期会话与长期知识
2. 记忆读取能按层命中，并返回可解释结果
3. 时间线查询能按类型、层级和元数据过滤
4. 长期知识向量检索与跨层候选聚合能工作

## 测试范围

### 单元测试

- `MemoryWriteServiceImpl` 的写入校验
- `MemoryReadServiceImpl` 的按层读取与排序
- `MemoryTimelineServiceImpl` 的 timeline 查询
- `MemoryVectorSupport`、`MemoryKeySupport`、存储 codec 等支持逻辑

### 集成/契约关注

- `MemoryReadService` / `MemoryWriteService` / `MemoryTimelineService` 的 Dubbo 契约
- 长期知识预热与 `LongTermMemoryVectorStore` 的协作

### 回归重点

- 不同 memory layer 的读取顺序与过滤行为稳定
- 读取结果要附带 retrieval explanation
- `dish-memory` 继续保持统一读写入口，不把存储逻辑重新塞回 Agent 或 Gateway

## 关键场景

1. 写入 session 级摘要后可按 session 检索命中
2. 结果按新到旧排序且 respects limit
3. timeline 能按 `approval_ticket`、`execution_summary` 等类型过滤
4. 长期知识写入后可用自然语言 query 命中
5. 短期记忆和长期知识可在同一次读取中汇总排序并返回统一解释

## 现有测试锚点

- `dish-memory/src/test/java/com/example/dish/memory/service/impl/MemoryReadWriteServiceImplTest.java`
- `dish-memory/src/test/java/com/example/dish/memory/service/impl/ApprovalTicketServiceImplTest.java`

## 最小验证命令

```bash
mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false
```

## 风险点与已知缺口

1. 当前阶段的长期知识召回仍偏基础向量检索，不应拿它承担 Phase 6 级别的检索质量承诺
2. 五层记忆模型在历史文档中有更远的长期设想，但当前代码能稳定验证的核心还是“短期时间线 + 长期知识基础”
