# Phase 2 Test Plan: Control Plane 与审批闭环

> 历史重建说明：本测试计划基于当前 Planner / Policy / Approval 代码与测试反推。它的重点是验证控制面契约和审批闭环是否真的成立，而不是事后补写一个理想化的治理平台验收单。

## 测试目标

验证 Phase 2 在四个方面成立：

1. Planner 能根据意图生成结构化 plan
2. Policy 能对执行节点给出稳定的 allow / deny / require approval 判断
3. Approval Ticket 能创建、查询和驱动后续闭环
4. Gateway 能构造 preview、pending、blocked 等控制面响应

## 测试范围

### 单元测试

- `ExecutionPlannerServiceImpl` 的 plan 生成
- `PolicyDecisionServiceImpl` / `PolicyRuleEngine` 的策略判断
- `OrchestrationControlServiceImpl` 的 preview、审批票据创建与阻断响应

### 集成/契约关注

- `dish-control-api` 契约与 Gateway 调用协作
- Planner / Policy / Approval 与 Gateway 的 Dubbo 边界

### 回归重点

- 当前代码里的退款申请样例等高风险动作必须走 `REQUIRE_APPROVAL`
- 缺少租户上下文时，高风险工单调用应被拒绝
- Preview 必须能同时看到步骤、图结构、memory hit 和审批提示

## 关键场景

1. 一般聊天意图生成单步 plan
2. 菜品或工单意图生成两步 serial plan
3. 普通查询被放行
4. 退款申请链样例被标记为需要审批
5. Gateway 能生成 approval pending response
6. Gateway 能生成 policy blocked response
7. Plan preview 能带出 graph nodes / edges 与 approvalRequiredCount

## 现有测试锚点

- `dish-planner/src/test/java/com/example/dish/planner/service/impl/ExecutionPlannerServiceImplTest.java`
- `dish-policy/src/test/java/com/example/dish/policy/service/impl/PolicyDecisionServiceImplTest.java`
- `dish-gateway/src/test/java/com/example/dish/gateway/service/impl/OrchestrationControlServiceImplTest.java`
- `dish-gateway/src/test/java/com/example/dish/gateway/service/impl/ControlPlaneQueryServiceImplTest.java`

## 最小验证命令

```bash
mvn test -pl dish-planner,dish-policy,dish-gateway -am -s settings-test.xml -DfailIfNoTests=false
```

## 风险点与已知缺口

1. 当前验证能证明审批闭环骨架成立，但不等于后续 runtime/replay 已经存在
2. Preview 依赖 memory hit 信息，因此后续记忆层改造需要保持这里的消费契约稳定
3. 这里验证的是平台治理审批，不等价于下游交易系统自身的退款业务审核
