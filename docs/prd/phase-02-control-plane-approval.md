# PRD: Phase 2 — Control Plane 与审批闭环

> 历史重建说明：本文件根据当前控制面代码、测试、历史技术文档与路线图反推 Phase 2 的需求边界。它不是当年的原始 planning 记录，但尽量只保留能被当前实现验证的阶段目标与约束。

## 为什么当时做

Phase 1 证明了 Agent 主链能跑，但也暴露了明显缺口：

- 路由之后的执行步骤仍过于依赖 Gateway 内部逻辑
- 高风险动作没有统一策略门禁
- 审批类流程无法挂起后再恢复
- 很难在执行前看到“系统准备怎么走”

餐饮业务里，查询订单和发起退款申请不是同一类风险。项目需要一个独立控制面，把规划、策略和审批从“能跑通的主链”里抽出来，形成稳定的治理骨架。

这里的审批闭环首先服务于 Agent 平台治理：平台要先决定“这个高风险业务动作能不能发起、是否需要挂起等待人工决策”。它不等于、也不替代下游交易/工单系统本身的退款业务审核链。

## 主要使用方

### 直接使用方

- Gateway 编排层
- Planner / Policy / Approval 相关服务研发
- 需要预览执行图和审批队列的控制台调用方

### 间接受益方

- 需要在后续阶段继续复用控制面契约的运行态、可观测性和检索治理模块

## 问题陈述

Phase 2 要解决的问题是：

1. 执行计划如何从 Gateway 逻辑里抽离成独立控制能力
2. 风险评估如何成为统一门禁，而不是由各个 Agent 自己决定
3. 审批型流程如何能挂起、查询、决策和恢复
4. 如何在真正执行前给出一份可读的 plan preview

## 阶段目标

1. 引入 `dish-control-api` 作为 Planner / Policy / Approval / Memory 的统一契约层
2. 建立 Planner 服务，把路由结果编译成结构化执行计划
3. 建立 Policy 服务，对执行节点做 allow / deny / require approval 判断
4. 建立 Approval Ticket 流程，支持挂起、查询、审批与恢复
5. 让 Gateway 能输出控制台可读的预览结果，而不是只输出最终回答

## 范围外

- 长期记忆、向量检索与召回解释
- 执行图持久化、replay 与 latest / graph 查询
- Prometheus / Grafana / Trace Bridge 平台观测
- 完整的 Graph-based execution 增强语义

## 成功标准

对历史 Phase 2 更真实的成功标准包括：

- `dish-control-api` 成为独立契约层
- Planner 能把不同意图编译成结构化 plan
- Policy 能根据上下文对节点给出 allow / deny / require approval
- Approval Ticket 能创建、查询、决策
- Gateway 能构造 approval pending response 和 plan preview

## 产品需求

### R1. 独立控制面

- Planner、Policy、Approval 等能力必须通过独立契约访问
- Gateway 不直接持有这些能力的内部实现细节

### R2. 执行规划

- 对话型、菜品问答型、工单型请求都应能生成结构化 plan
- plan 至少包含节点、边、执行模式等执行前信息

### R3. 策略门禁

- 高风险业务动作必须在执行前经过策略判断
- 策略至少支持：
  - `ALLOW`
  - `DENY`
  - `REQUIRE_APPROVAL`

### R4. 审批闭环

- 需要审批的动作不能直接执行
- 系统必须能创建审批票据并向调用方返回可恢复线索
- 审批通过或拒绝后，系统能继续后续处理链路
- 平台审批解决的是“Agent 是否允许继续发起该动作”，不替代下游业务系统自身的审批状态机

### R5. 控制台预览

- 调用方在执行前应能读取 plan preview
- preview 至少展示：
  - execution steps
  - graph nodes / edges
  - memory hit 摘要
  - approval 风险提示

## 代码与文档对齐证据

- `dish-control-api/src/main/java/.../planner/`
- `dish-control-api/src/main/java/.../policy/`
- `dish-control-api/src/main/java/.../approval/`
- `dish-planner/src/main/java/com/example/dish/planner/service/impl/ExecutionPlannerServiceImpl.java`
- `dish-policy/src/main/java/com/example/dish/policy/service/impl/PolicyDecisionServiceImpl.java`
- `dish-policy/src/main/java/com/example/dish/policy/support/PolicyRuleEngine.java`
- `dish-gateway/src/main/java/com/example/dish/gateway/service/impl/OrchestrationControlServiceImpl.java`
- `docs/technical/phase-02-control-plane-approval-technical-design.md`

## 留给后续阶段的问题

- 审批和 preview 已形成治理骨架，但还缺长期记忆与检索底座
- plan 和 policy 已可查询，但执行过程还不能持久化回放
- 控制面可读性提升了，仍缺平台级观测和跨链路 trace 深链
