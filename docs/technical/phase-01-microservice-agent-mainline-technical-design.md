# Phase 1 Technical Design: 微服务底座与 Agent 主链路

> 历史重建说明：本文件不是当年的原始技术设计，而是基于当前代码、测试、历史架构说明和路线图反推得到的规范化 historical technical design。它只记录 Phase 1 真正已交付、且仍可被实现验证的技术边界。

## 设计目标与范围

Phase 1 的任务不是把餐饮 AI 一次性做完整，而是先建立一条稳定的企业级主链路，让自然语言请求能够：

- 进入统一 Gateway
- 被路由到正确 Agent
- 在最小可用的执行步骤模型中完成调用
- 以统一结果格式返回

本阶段负责建立：

- `dish-gateway` 作为统一入口
- `RoutingAgent` 驱动的基础意图路由
- `dish-agent-dish`、`dish-agent-workorder`、`dish-agent-chat` 三类 Agent 主路径
- 最小可用的执行步骤与响应聚合
- Java / Spring / Dubbo 微服务底座

本阶段不负责：

- 独立控制面、审批与策略门禁
- 统一记忆与长期知识检索底座
- persisted execution runtime 与 replay
- 平台级观测与 trace bridge

## 相关需求映射

Phase 1 主要对应这些历史需求：

1. 用户请求必须先进入统一业务入口，而不是让每个 Agent 自己接流量
2. 菜品问答、工单动作、闲聊应有最小分工，而不是全部混成单体 Agent
3. 路由失败时系统必须安全降级，而不是直接抛错
4. 微服务之间应有稳定 RPC 方式，为后续控制面与平台化留出边界

## 架构概览

Phase 1 的最小主链路如下：

```text
HTTP request
  -> dish-gateway
  -> RoutingAgent
  -> target agent (dish / workorder / chat)
  -> response aggregator
  -> unified GatewayResponse
```

这一阶段的系统形态已经具备今天分层架构的最初骨架：

- `dish-gateway`
  - 负责接收请求、构造上下文、执行路由和返回统一结果
- `dish-agent-dish`
  - 负责餐饮知识问答主路径
- `dish-agent-workorder`
  - 负责订单、库存、退款等业务动作的最小工具入口
- `dish-agent-chat`
  - 负责通用闲聊与安全兜底
- `dish-common`
  - 负责共享上下文、路由契约和基础执行结构

## 模块职责与边界

### `dish-gateway`

Phase 1 的 Gateway 主要承担：

- HTTP 入口
- `sessionId` / `storeId` 等上下文贯通
- 路由调度
- 执行步骤主链
- 统一结果聚合

它不负责：

- 高风险动作最终决策
- 长期知识持久化
- 审批票据与恢复

### `dish-agent-dish`

负责餐饮知识问答链的最小实现，包括：

- RAG 检索入口
- ReAct 风格多步思考/检索/回答主路径

当前代码证据主要在：

- [DishReActEngine.java](/Users/ccomma/Desktop/dish-agent/dish-agent-dish/src/main/java/com/example/dish/service/DishReActEngine.java)
- `rag/` 相关目录

### `dish-agent-workorder`

负责库存、订单和退款等业务动作的最小可用后端适配。当前更像业务动作入口与 mock backend 的承载层，而不是完整控制平台。

当前代码证据主要在：

- `tools/backend/MockWorkOrderBackendGateway.java`

### `dish-agent-chat`

负责兜底聊天路径，在路由失败或通用对话场景下提供安全回退。

## 核心数据流与接口契约

### 路由契约

Phase 1 已经建立 `RoutingDecision` 这一类共享契约，用于表达：

- `intent`
- `targetAgent`
- `context`
- `executionMode`
- 最小 `executionSteps`

这意味着 Gateway 和 Agent 之间不是仅靠自由文本约定，而是已经有结构化路由结果。

### 执行与响应聚合

在 Gateway 侧，`ChatExecutionServiceImpl` 已体现出这条统一执行主链：

1. 处理输入合法性
2. 调用 `RoutingAgent`
3. 执行单步或最小多步路径
4. 调用 `ResponseAggregator`
5. 输出统一 `GatewayResponse`

## 失败模式与恢复行为

Phase 1 明确处理的失败模式包括：

1. 用户消息为空
   - Gateway 在路由前直接拒绝
2. 意图抽取失败
   - `RoutingAgent` 走 Chat 兜底，而不是中断整条链
3. 业务动作后端异常
   - 通过统一响应封装向上返回，不让业务调用方直接感知底层 Provider 细节

## 测试影响

这一阶段最重要的测试关注点是：

1. 路由失败时必须安全降级
2. 不同意图能命中正确 Agent
3. 单步执行与响应聚合成立
4. WorkOrder mock backend 的库存、订单、退款基础行为成立

现有测试锚点：

- [RoutingAgentTest.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/test/java/com/example/dish/gateway/agent/RoutingAgentTest.java)
- [ChatExecutionServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/test/java/com/example/dish/gateway/service/impl/ChatExecutionServiceImplTest.java)
- [MockWorkOrderBackendGatewayTest.java](/Users/ccomma/Desktop/dish-agent/dish-agent-workorder/src/test/java/com/example/dish/tools/backend/MockWorkOrderBackendGatewayTest.java)

## Trade-off 与未选方案

### 为什么先用 Gateway + 多 Agent，而不是单体聊天服务

因为餐饮业务从一开始就同时包含：

- 菜品问答
- 工单动作
- 闲聊兜底

如果一开始做成单体聊天服务，后续一旦引入风险门禁、审批、记忆和运行态，结构会很快失控。

### 为什么这时不引入更复杂的执行图或 Agent 自主增强

Phase 1 的目标只是建立可靠主链。像并行执行、动态路由、子图展开、Reflexion 等更强能力，在当前阶段还没有足够的治理、记忆和 runtime 基础支撑。

## 与后续阶段的关系

Phase 1 为后续所有阶段奠定了最重要的前提：

- Phase 2 在这条主链上抽出控制面
- Phase 3 在这条主链上接入统一记忆读写
- Phase 4 让这条主链产生 persisted execution runtime
- Phase 5 让这条主链可以被 metrics 和 trace 观测

也就是说，Phase 1 真正交付的不是“一个会聊天的 Demo”，而是一条可继续承载治理、记忆和平台化能力的业务执行主链。
