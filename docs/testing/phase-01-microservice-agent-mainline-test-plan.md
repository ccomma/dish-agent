# Phase 1 Test Plan: 微服务底座与 Agent 主链路

> 历史重建说明：本测试计划根据当前代码与现存测试反推 Phase 1 当时最应该覆盖的验证面。它优先记录“今天仍能验证的行为”，不伪造当年的完整验收现场。

## 测试目标

验证 Phase 1 建立的微服务主链与 Agent 主路径在四个方面成立：

1. Gateway 能安全接住请求并完成基础路由
2. 最小可用的 Agent 执行主链能返回统一结果
3. 工单 / 菜品 / 闲聊等基础能力有可验证入口
4. 主链在路由失败或输入异常时有安全兜底

## 测试范围

### 单元测试

- `RoutingAgent` 的意图路由与兜底
- `ChatExecutionServiceImpl` 的空输入防御和单步执行聚合
- `ResponseAggregator` / Session 相关轻量行为
- `MockWorkOrderBackendGateway` 的工单后端 mock 行为

### 集成/契约关注

- `dish-gateway` 到业务 Agent 的基础调用边界
- Dubbo 契约与模块依赖能正常编译通过

### 回归重点

- 路由失败时必须走安全 Chat 路径
- 工单查询与退款 mock 不应因为后续控制面或记忆改造而失效

## 关键场景

1. 查询类请求被正确路由到工单 Agent
2. 菜品类请求进入菜品知识主链
3. 路由失败时自动降级到 Chat
4. 空消息在路由前被拦截
5. 单步执行完成后 Gateway 能输出统一 `GatewayResponse`

## 现有测试锚点

- `dish-gateway/src/test/java/com/example/dish/gateway/agent/RoutingAgentTest.java`
- `dish-gateway/src/test/java/com/example/dish/gateway/service/impl/ChatExecutionServiceImplTest.java`
- `dish-agent-workorder/src/test/java/com/example/dish/tools/backend/MockWorkOrderBackendGatewayTest.java`

## 最小验证命令

```bash
mvn test -pl dish-gateway,dish-agent-workorder -am -s settings-test.xml -DfailIfNoTests=false
```

## 风险点与已知缺口

1. `dish-agent-dish` 当前仓库里没有独立 `src/test/java` 覆盖，因此菜品 Agent 更依赖 gateway 主链和后续阶段回归来间接验证
2. 当前可验证重点是主链和边界，不是模型回答质量
