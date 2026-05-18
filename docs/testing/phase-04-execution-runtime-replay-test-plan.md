# Phase 4 Test Plan: Execution Runtime 与回放

> 历史重建说明：本测试计划根据当前 execution runtime 代码与测试反推。它聚焦的是 persisted graph、事件流、projector 和恢复链，而不是未来完整 graph engine 的所有语义。

## 测试目标

验证 Phase 4 在四个方面成立：

1. execution graph snapshot 能被初始化并持久化
2. execution event 能有序追加并形成 replay 事件流
3. latest / graph / replay 三类读取成立
4. 审批恢复链能消费 persisted runtime，而不是依赖临时上下文

## 测试范围

### 单元测试

- `ExecutionRuntimeWriteServiceImpl` 初始化与追加事件
- `ExecutionRuntimeReadServiceImpl` 的 latest / graph / replay
- `ExecutionRuntimeGraphProjector` 的状态投影
- `ExecutionResumeServiceImpl` 的恢复逻辑

### 集成/契约关注

- `dish-control-api` execution 契约
- `dish-memory` runtime 读写与 `dish-gateway` 恢复链的协作

### 回归重点

- graph 与 replay 不能各自维护一套不一致状态
- runtime 存储不应回退成 service 内部静态状态或直接构造存储对象
- approval resume 继续依赖 persisted graph

## 关键场景

1. 初始化 graph 后 latest / graph 查询可读
2. 追加多个事件后 replay 顺序稳定
3. projector 能把节点状态从 `PENDING` 推到 `RUNNING`、`SUCCEEDED`
4. 审批恢复在 graph 缺失时应直接返回，不伪造继续执行

## 现有测试锚点

- `dish-memory/src/test/java/com/example/dish/memory/service/impl/ExecutionRuntimeServiceImplTest.java`
- `dish-gateway/src/test/java/com/example/dish/gateway/service/impl/ControlPlaneQueryServiceImplTest.java`

## 最小验证命令

```bash
mvn test -pl dish-memory,dish-gateway -am -s settings-test.xml -DfailIfNoTests=false
```

## 风险点与已知缺口

1. 当前阶段交付的是 runtime / replay 底座，不代表完整 graph-based execution 语义已经实现
2. Runtime 已可读可回放，但还没有进入统一 metrics / Grafana / Tempo 可观测面
