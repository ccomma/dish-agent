# PRD: Phase 1 — 微服务底座与 Agent 主链路

> 历史重建说明：本文件不是当年原始 PRD，而是基于当前代码、现存技术文档、测试与路线图反推得到的 Phase 1 需求摘要。它的目标是帮助后续阅读者理解 Phase 1 当时真正要解决的问题、建立的边界和交付的最小结果。

## 为什么当时做

项目最初需要的不是“更多 AI 名词”，而是一条能在餐饮业务中真实跑通的 Agent 主链路：

- 用户请求先进入统一 Gateway，而不是直接散落到各个 Agent
- 系统能够根据意图把请求路由到菜品问答、工单/订单、闲聊等不同能力
- Agent 的输出能够被聚合成统一响应，而不是每个 Provider 自带一套耦合逻辑
- 整个系统要建立在适合长期演进的 Java / Spring / Dubbo 微服务底座上

如果 Phase 1 不先把主链路和模块骨架搭起来，后续的审批、记忆、回放、可观测性都没有稳定落点。

## 主要使用方

### 直接使用方

- 通过 `dish-gateway` 接收用户请求的餐饮业务入口
- `dish-agent-dish`、`dish-agent-workorder`、`dish-agent-chat` 三类业务 Agent
- 后续需要在统一执行链路上叠加规划、策略、记忆和观测能力的研发人员

### 非目标使用方

- 需要复杂审批链或执行回放的控制台场景
- 需要跨会话记忆、长期知识检索的高级 RAG 场景

## 问题陈述

Phase 1 要解决的核心问题是：

1. 用户请求如何进入统一的微服务主链，而不是每个 Agent 自己接入口
2. 不同业务意图如何稳定路由到正确 Agent
3. Agent 执行步骤如何以统一结构描述，而不是写死在控制器或 Provider 里
4. 为什么要尽早把 Gateway、Agent Cluster 和控制接口分层，而不是先做一个单体 Demo

## 阶段目标

1. 建立以 `dish-gateway` 为入口的统一请求主链路
2. 建立 `RoutingAgent` 驱动的意图路由与安全兜底
3. 让 `dish-agent-dish`、`dish-agent-workorder`、`dish-agent-chat` 形成可独立部署的 Agent Cluster
4. 建立最小可用的 ReAct 执行主路径与响应聚合机制
5. 用 Dubbo 契约和模块拆分为后续控制面演进预留稳定边界

## 范围外

- 审批挂起、审批恢复与策略门禁
- 跨会话记忆、长期知识检索和召回解释
- 执行图持久化、回放与控制台查询
- Prometheus / Grafana / Trace Bridge 等平台观测能力

## 成功标准

对历史 Phase 1 来说，更真实的成功标准不是抽象指标，而是这些事实已经成立：

- Gateway 能接住用户请求并调用 `RoutingAgent`
- 路由失败时能安全降级到 Chat 路径
- 基础执行步骤可被统一表示并调度
- 菜品问答、工单查询/退款、通用闲聊都具备最小可用调用链
- 微服务编译与核心单测通过，主链路不依赖单体硬编码

## 产品需求

### R1. 统一入口

- 所有业务请求统一进入 `dish-gateway`
- Gateway 负责路由、执行与结果聚合，不要求调用方理解内部 Agent 拓扑

### R2. 意图路由

- 系统必须根据用户输入识别基本意图
- 路由失败时必须有安全兜底路径，而不是直接报错
- 路由结果要显式包含 `targetAgent`、`intent`、`context` 和最小执行信息

### R3. Agent 主链路

- 至少支持三类基础能力：
  - 菜品/知识问答
  - 工单/订单/退款相关操作
  - 通用闲聊兜底
- 不同 Agent 之间不直接互调，统一经 Gateway 编排

### R4. 执行步骤与响应聚合

- 执行步骤需要能以统一数据结构描述
- Gateway 负责把单步或多步 Agent 响应聚合成统一返回格式

### R5. 技术底座

- 微服务之间采用 Java / Spring / Dubbo 主栈
- 关键上下文（如 `sessionId`、`storeId`、`traceId`）在主链路里有稳定传递方式

## 代码与文档对齐证据

以下实现可以视为这份历史 PRD 的主要事实来源：

- `dish-gateway/src/main/java/com/example/dish/gateway/agent/RoutingAgent.java`
- `dish-gateway/src/main/java/com/example/dish/gateway/service/impl/ChatExecutionServiceImpl.java`
- `dish-agent-dish/src/main/java/com/example/dish/service/DishReActEngine.java`
- `dish-agent-workorder/src/main/java/com/example/dish/tools/backend/MockWorkOrderBackendGateway.java`
- `docs/technical/phase-01-microservice-agent-mainline-technical-design.md`
- `docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md`

## 留给后续阶段的问题

- 路由与执行步骤还缺少独立控制面来做 preview、审批和策略门禁
- 菜品问答路径已有 RAG/Agent 基础，但还缺统一记忆与检索底座
- 主链路虽然能执行，但还不能解释、回放和观察每次执行过程
