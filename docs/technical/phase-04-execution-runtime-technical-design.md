# Phase 4 Technical Design: Execution Runtime 与回放

> 定位说明：本文件补齐 Phase 4 的历史技术设计，保留为 Execution Runtime、事件流与 replay 能力的阶段性技术契约和后续实现参考。它不是当前 Phase 6 的正式 technical contract，但当任务涉及运行态、回放、控制台查询或审批恢复链时，应优先把这里的结论与当前代码实现对照。

## 设计目标与范围

Phase 4 的目标不是重做 Agent 推理逻辑，而是把一次业务执行从“只在当前线程里发生”升级为“可持久化、可查询、可回放、可恢复”的运行态系统。

本阶段负责建立：

- `Execution Graph` 的持久化快照
- 事件流追加与状态投影
- latest / graph / replay 三类查询能力
- 审批挂起后的 execution 恢复与取消链
- 面向 Gateway 控制台和后续 Mission Control 的运行态读模型

本阶段不负责：

- 完整的 Graph-based 执行引擎演进
- 多子图、动态边、并行扇出等更强执行语义
- 观测平台化本身（这属于后续可观测 phase）

## 相关需求映射

Phase 4 主要服务这些长期产品要求：

1. 执行链路必须可追溯，不能把 Agent 动作变成黑盒
2. 审批型流程需要在挂起后继续执行或拒绝取消
3. 控制台需要能读取当前执行图、历史事件和 replay 结果
4. 后续观测、审计和排障都需要建立在统一的运行态证据之上

## 架构概览

Phase 4 的实际运行态主链如下：

```text
Gateway execution
  -> 初始化 execution graph
  -> 逐步发布节点状态事件
  -> dish-memory 持久化 graph + replay events
  -> runtime projector 推导最新 graph view
  -> Gateway / Control Plane 查询 latest / graph / replay
  -> approval resume / reject 基于已持久化 graph 继续执行
```

职责分布：

- `dish-gateway`
  - 负责产出 execution graph 初始快照
  - 负责发布节点状态和执行汇总事件
  - 负责基于 runtime 视图做审批恢复和控制台查询聚合
- `dish-memory`
  - 负责持久化运行态快照与 replay 事件
  - 负责把 graph + events 投影成稳定查询视图
- `dish-control-api`
  - 负责暴露稳定的 runtime 读写契约

## 接口与数据契约

Phase 4 的稳定对外契约主要落在 `dish-control-api`：

- [ExecutionRuntimeWriteService.java](/Users/ccomma/Desktop/dish-agent/dish-control-api/src/main/java/com/example/dish/control/execution/service/ExecutionRuntimeWriteService.java)
  - `initialize(ExecutionGraphSnapshotWriteRequest)`
  - `appendEvent(ExecutionEventAppendRequest)`
- [ExecutionRuntimeReadService.java](/Users/ccomma/Desktop/dish-agent/dish-control-api/src/main/java/com/example/dish/control/execution/service/ExecutionRuntimeReadService.java)
  - `latest(ExecutionLatestQueryRequest)`
  - `graph(ExecutionGraphQueryRequest)`
  - `replay(ExecutionReplayQueryRequest)`

这些契约的设计要点：

1. 写侧只暴露“初始化 graph”和“追加事件”两种原语，避免 Gateway 直接写内部存储模型
2. 读侧把使用场景分成：
   - 当前 session 最新 execution
   - 指定 executionId 的 graph 视图
   - 指定 executionId 的 replay 事件流
3. Gateway 与控制台不直接理解存储细节，只消费投影后的稳定读模型

## 状态、存储与生命周期

Phase 4 的运行态在 `dish-memory` 中由以下结构承接：

- [ExecutionRuntimeState.java](/Users/ccomma/Desktop/dish-agent/dish-memory/src/main/java/com/example/dish/memory/model/ExecutionRuntimeState.java)
  - `graph`
  - `events`
- [ExecutionRuntimeStorage.java](/Users/ccomma/Desktop/dish-agent/dish-memory/src/main/java/com/example/dish/memory/storage/ExecutionRuntimeStorage.java)
  - 保存 execution 状态
  - 维护 session 最新 execution 索引
  - 维护 plan 到 execution 的索引
- [ExecutionRuntimeGraphProjector.java](/Users/ccomma/Desktop/dish-agent/dish-memory/src/main/java/com/example/dish/memory/runtime/ExecutionRuntimeGraphProjector.java)
  - 根据事件流推导最新 graph 视图

生命周期分成两段：

1. 初始化
   - Gateway 创建初始 `ExecutionGraphViewResult`
   - 通过 `initialize(...)` 写入空事件列表的初始 state
   - 同步维护 session / plan 索引

2. 运行中与结束后
   - 每个节点状态变化都通过 `appendEvent(...)` 追加事件
   - projector 基于事件刷新 graph view
   - read service 按需返回 latest / graph / replay

## 关键实现边界

### 写服务门面只做写入协调

[ExecutionRuntimeWriteServiceImpl.java](/Users/ccomma/Desktop/dish-agent/dish-memory/src/main/java/com/example/dish/memory/service/impl/ExecutionRuntimeWriteServiceImpl.java) 只负责：

- 校验写请求
- 保存 graph 初始化状态
- 追加 replay 事件
- 调用 projector 刷新 graph
- 维护 session / plan 索引

它不负责：

- Gateway 的步骤编排
- 控制台聚合展示
- 审批恢复决策

### 读服务门面只做查询协调

[ExecutionRuntimeReadServiceImpl.java](/Users/ccomma/Desktop/dish-agent/dish-memory/src/main/java/com/example/dish/memory/service/impl/ExecutionRuntimeReadServiceImpl.java) 只负责：

- latest / graph / replay 三种查询入口
- 装配当前 graph 视图
- 保证 replay 和 graph 查询结果一致

它不负责：

- 直接修改 runtime 状态
- 业务侧流程编排

### Gateway 负责执行恢复

[ExecutionResumeServiceImpl.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/main/java/com/example/dish/gateway/service/impl/ExecutionResumeServiceImpl.java) 体现了 Phase 4 一个很关键的业务价值：审批通过或拒绝之后，系统不是重新“猜测怎么继续”，而是基于已持久化 graph 找到待执行节点并恢复。

这说明 Phase 4 的 runtime 不是只为了展示，而是实实在在支撑：

- approval granted 后继续执行
- approval rejected 后取消剩余节点
- 控制台读取真实 execution state

## 失败模式与恢复行为

Phase 4 需要显式处理的失败模式包括：

1. `executionId` 缺失或 graph 未初始化
   - 写服务拒绝追加事件
   - 读服务返回空结果，不伪造 graph

2. session 查询找不到 latest execution
   - `latest(...)` 返回空
   - 控制台层自行决定展示“暂无运行态”

3. replay 与 graph 状态不一致
   - 通过统一 projector 和读服务重用 graph 逻辑，避免两套独立状态推导

4. 审批恢复时 graph 不存在
   - `ExecutionResumeServiceImpl` 直接返回，不继续推测执行

5. 某个恢复步骤执行失败
   - 发布失败事件
   - 取消后续节点
   - 写入最终 summary

## 观测与运维约束

Phase 4 虽然不直接拥有完整可观测平台，但必须为后续观测层提供稳定锚点：

- `traceId` 必须贯穿 runtime 事件与 graph 查询
- replay 事件顺序必须可用于控制台回放
- latest / graph / replay 的响应结构应足够稳定，避免前端或运维脚本频繁适配

也就是说，Phase 4 交付的是“可被观测层消费的运行态基础”，而不是完整 dashboard 体验本身。

## 测试影响

这一阶段最关键的测试关注点应包括：

1. graph 初始化后可被 latest / graph 查询读取
2. append event 后 projector 能正确刷新节点状态
3. replay 事件顺序与数量稳定
4. approval resume / reject 能基于已持久化 graph 正常工作
5. 运行态读写实现不直接 new 存储对象，保持可测试依赖注入边界

当前代码里已经有相应回归测试基础，例如：

- [ExecutionRuntimeServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-memory/src/test/java/com/example/dish/memory/service/impl/ExecutionRuntimeServiceImplTest.java)
- [ControlPlaneQueryServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/test/java/com/example/dish/gateway/service/impl/ControlPlaneQueryServiceImplTest.java)

## Trade-off 与未选方案

### 为什么先做 graph snapshot + event replay，而不是一步到位上完整 graph engine

因为当前阶段更高优先级的问题是：

- execution 是否可追溯
- approval 后能否恢复
- 控制台是否能读到真实运行态

这些问题先通过“graph snapshot + 事件流 + projector”就能解决。  
完整的 graph execution semantics 可以后续再增强。

### 为什么 runtime 写在 `dish-memory`

因为 `dish-memory` 本来就承担持久化、查询和回放友好的读写责任，把 execution runtime 放在这里，能让：

- 运行态与记忆/索引层共享持久化能力
- Gateway 保持 orchestration，而不把状态写逻辑堆进自己
- 控制面查询统一经 Dubbo 契约访问

## 与后续阶段的关系

Phase 4 交付的不是最终形态，而是一个稳定底座。后续能力都建立在它之上：

- Phase 5 的 observability / trace bridge 消费它的 runtime 证据
- 审批链恢复逻辑依赖它的 persisted graph
- 更强的 graph-based execution 演进，可在当前 snapshot + event + projector 模型之上继续扩展

需要明确的一点是：

- [ADR-004-graph-based-execution.md](/Users/ccomma/Desktop/dish-agent/docs/adr/ADR-004-graph-based-execution.md) 描述的是更强的未来演进方向
- 它不等于 Phase 4 当时已经完整交付的执行语义
- 当前 Phase 4 的正式历史交付，应以“Execution Runtime、事件流与 replay 底座”来理解
