# PRD: Phase 4 — Execution Runtime 与回放

> 历史重建说明：本文件基于运行态相关代码、控制台查询实现、测试和新补齐的历史技术设计反推而来。它描述的是 Phase 4 真正交付的运行态底座，而不是更远期的完整 graph engine 愿景。

## 为什么当时做

到 Phase 3 为止，系统已经能规划、审批、检索，但执行本身仍像黑盒：

- 一次执行结束后很难回答“中间发生了什么”
- 审批挂起后恢复依赖当前线程上下文，不够稳定
- 控制台缺少统一读取 execution 状态、graph 和事件流的方式
- 后续 observability 想做深链，也缺少稳定 runtime 证据层

因此 Phase 4 的真正任务不是重新设计 Agent，而是让每次执行都变成“可持久化、可查询、可回放、可恢复”的运行态对象。

## 主要使用方

### 直接使用方

- `dish-gateway` 执行主链
- 控制台查询与审批恢复链
- 需要读取 latest / graph / replay 结果的控制面调用方

### 间接受益方

- 后续 Mission Control / Trace Bridge / observability 能力
- 需要基于 persisted execution 做排障和演示的研发或面试使用者

## 问题陈述

Phase 4 解决的问题是：

1. 执行图如何被初始化并持久化，而不是只活在一次请求里
2. 节点状态变化如何形成有序事件流
3. 控制台如何读取 latest、graph 和 replay 三类运行态视图
4. 审批通过/拒绝后如何基于 persisted graph 恢复或取消执行

## 阶段目标

1. 建立 execution graph snapshot 的写入入口
2. 建立 execution event replay 的追加与读取入口
3. 建立 projector，把 graph + events 投影成稳定读模型
4. 建立 session latest / execution graph / execution replay 三类查询
5. 让审批恢复链建立在 persisted runtime 上，而不是临时内存状态上

## 范围外

- 完整 Graph-based execution 增强语义
- 子图、动态边、并行扇出等未来执行模型
- 全量观测平台和指标看板

## 成功标准

历史 Phase 4 的可验证退出结果包括：

- Gateway 能初始化 execution graph
- 节点状态变化能被追加到 replay 事件流
- 读服务能返回 latest / graph / replay
- projector 能根据事件推导最新 graph 状态
- 审批恢复链可基于 persisted graph 正常继续

## 产品需求

### R1. 运行态持久化

- 每次正式 execution 都必须有可持久化的 graph 快照
- 运行中事件必须可按顺序追加

### R2. 运行态读模型

- 系统必须支持：
  - 查询 session 最新 execution
  - 查询指定 execution 的 graph
  - 查询指定 execution 的 replay 事件流

### R3. 审批恢复

- 审批通过后，系统应能基于已有 graph 继续执行
- 审批拒绝后，系统应能取消剩余执行并留下 summary

### R4. 控制台消费

- 控制台与控制面不直接读取底层存储结构
- 它们只消费稳定的 runtime 读模型

## 代码与文档对齐证据

- `dish-control-api/src/main/java/.../execution/`
- `dish-memory/src/main/java/com/example/dish/memory/service/impl/ExecutionRuntimeReadServiceImpl.java`
- `dish-memory/src/main/java/com/example/dish/memory/service/impl/ExecutionRuntimeWriteServiceImpl.java`
- `dish-memory/src/main/java/com/example/dish/memory/runtime/ExecutionRuntimeGraphProjector.java`
- `dish-memory/src/main/java/com/example/dish/memory/storage/ExecutionRuntimeStorage.java`
- `dish-gateway/src/main/java/com/example/dish/gateway/service/impl/ExecutionResumeServiceImpl.java`
- `docs/technical/phase-04-execution-runtime-technical-design.md`

## 留给后续阶段的问题

- runtime 已能回放和恢复，但还缺平台级指标、trace drill-down 和 dashboard 深链
- graph snapshot + event replay 已建立基础，但更强执行语义仍留给未来演进
