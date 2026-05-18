# Phase 2 Technical Design: Control Plane 与审批闭环

> 历史重建说明：本文件基于当前 Planner / Policy / Approval 相关代码、测试、历史技术文档与路线图反推而来。它记录的是 Phase 2 真实落地的控制面骨架，而不是后续扩写出来的完整安全治理平台。

## 设计目标与范围

Phase 2 的核心任务是把“能跑的执行主链”升级为“可治理的执行主链”。重点不在模型本身，而在于把规划、策略和审批从 Gateway 内部逻辑中抽出来。

本阶段负责建立：

- `dish-control-api` 作为控制面契约层
- `dish-planner` 的 plan 生成能力
- `dish-policy` 的节点级策略判断
- `ApprovalTicket` 的创建、查询和决策闭环
- Gateway 的 `plan preview` 与 approval pending / blocked 响应

本阶段不负责：

- 长期记忆与统一检索底座
- persisted execution runtime 与 replay
- 平台级 observability 与 trace bridge
- 完整企业级 RBAC / 灰度 / 生命周期平台

## 相关需求映射

Phase 2 主要对应这些历史需求：

1. 执行计划不能长期硬编码在 Gateway 里
2. 高风险业务动作必须有统一策略门禁
3. 审批动作需要结构化票据和恢复线索
4. 控制台和调用方需要在执行前看到系统准备怎么做

## 架构概览

Phase 2 的控制面主链如下：

```text
Gateway routing result
  -> planner builds execution plan
  -> policy evaluates execution step
  -> approval ticket created when required
  -> Gateway returns preview / pending / blocked response
```

职责分布：

- `dish-control-api`
  - Planner / Policy / Approval / Memory 的稳定 RPC 契约
- `dish-planner`
  - 根据意图和上下文构造 `ExecutionPlan`
- `dish-policy`
  - 根据节点、上下文和租户信息给出 allow / deny / require approval
- `dish-gateway`
  - 负责拼装 preview、创建审批票据、构造 pending / blocked 响应

## 模块职责与边界

### `dish-control-api`

这是 Phase 2 最重要的稳定边界之一。它把原本可能耦合在 Gateway 里的治理能力抽成了独立契约。

当前已形成的核心契约包括：

- planner request / result
- policy evaluation request / result
- approval ticket create / get / decide

### `dish-planner`

`ExecutionPlannerServiceImpl` 当前交付的是“最小可用 planning 骨架”：

- 根据意图生成单步或多步 plan
- 通过 `ExecutionPlanFactory` 把 chat / dish / workorder 等路径映射为节点图

它不负责：

- 执行 runtime 持久化
- 复杂图语义、子图或动态路由

### `dish-policy`

`PolicyDecisionServiceImpl` + `PolicyRuleEngine` 交付的是最小策略门禁：

- `ALLOW`
- `DENY`
- `REQUIRE_APPROVAL`

当前已被代码验证的重点是：

- 以退款申请链作为高风险治理样例，平台可在发起工单前要求审批
- 缺少租户上下文的工单请求可以被阻断

这里的 `REQUIRE_APPROVAL` 表示“平台层在继续执行前先挂起并等待人工决策”，不是说 Gateway 自己替代交易系统去完成最终退款审核。

它不等于：

- 完整 RBAC 平台
- 全量频控、合规和多租户策略编排平台

### `dish-gateway`

Gateway 在这一阶段新增的不是“更多业务逻辑”，而是：

- 读取 Planner 结果
- 读取 Policy 决策
- 创建 Approval Ticket
- 生成 Plan Preview
- 生成 Pending / Blocked 响应

对应实现核心在：

- [OrchestrationControlServiceImpl.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/main/java/com/example/dish/gateway/service/impl/OrchestrationControlServiceImpl.java)

## 核心数据流与接口契约

### 规划契约

Phase 2 已经把 plan 抽象成：

- 节点
- 边
- 执行模式
- metadata

这让执行前预览与执行中恢复拥有共同结构基础。

### 策略判断契约

`PolicyEvaluationResult` 用于承载：

- decision
- policy identifier / version

Gateway 并不自己推测风险，而是消费 Policy 的显式判断结果。

### 审批契约

`ApprovalTicketService` 当前暴露：

- `create`
- `get`
- `decide`

这意味着审批已经不是 Gateway 内部临时状态，而是控制面管理对象。

### Preview 契约

`PlanPreviewResponse` 当前已能承载：

- steps
- graph nodes / edges
- memory hit
- approval required count

## 失败模式与恢复行为

Phase 2 明确需要处理的失败模式包括：

1. Planner 返回空 plan
   - Gateway 回退到路由结果自带的 legacy steps
2. 高风险节点需要审批
   - 不继续执行，改为创建审批票据并返回 pending response
3. 策略显式阻断
   - 返回 blocked response，而不是静默吞掉
4. Preview 所需的 memory hit 不可用
   - preview 仍可返回，但 memory 相关字段应降级为空或 false

## 测试影响

这一阶段最关键的测试关注点包括：

1. Planner 能构造不同意图的 plan
2. Policy 能稳定区分 allow / deny / require approval
3. Gateway 能生成 pending / blocked / preview 响应
4. Approval Ticket 创建链可正常工作

现有测试锚点：

- [ExecutionPlannerServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-planner/src/test/java/com/example/dish/planner/service/impl/ExecutionPlannerServiceImplTest.java)
- [PolicyDecisionServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-policy/src/test/java/com/example/dish/policy/service/impl/PolicyDecisionServiceImplTest.java)
- [OrchestrationControlServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/test/java/com/example/dish/gateway/service/impl/OrchestrationControlServiceImplTest.java)
- [ControlPlaneQueryServiceImplTest.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/test/java/com/example/dish/gateway/service/impl/ControlPlaneQueryServiceImplTest.java)

## Trade-off 与未选方案

### 为什么要把 Planner / Policy 抽成独立控制面

因为一旦审批和风险进入链路，如果仍把这些能力写在 Gateway 或 Agent 内部：

- 很难预览 plan
- 很难解释阻断原因
- 很难在后续阶段复用执行图、memory hit 和审批证据

同时，它解决的是 Agent 平台治理，而不是重建下游业务系统已有的生命周期。像退款这样的链路，控制面的职责是决定“Agent 此刻能否发起这次动作”，不应该和交易系统后续自己的审核/履约状态机混成一层。

### 为什么这里只做最小治理骨架，而不直接做完整安全平台

因为这时系统还缺：

- 统一记忆与知识底座
- persisted runtime
- 观测与排障能力

完整安全/生命周期平台在这个阶段投入过重，也缺少足够的运行态证据支撑。

## 与后续阶段的关系

Phase 2 交付了治理骨架，为后续几步提供了明确基础：

- Phase 3 可以把 memory hit 纳入 preview 与执行上下文
- Phase 4 可以把 plan 和 approval 结果写入 execution runtime
- Phase 5 可以把审批与执行过程接入 metrics / traces

所以它真正的价值不是“多了一个审批功能”，而是系统第一次有了**可规划、可判断、可挂起**的控制面。
