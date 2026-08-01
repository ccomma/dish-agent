# Phase 7 测试计划：智能对话引擎

## 验证目标与范围

验证多轮上下文只在同租户、同 session 内生效，当前轮显式值优先，关键槽位缺失时安全澄清且不进入执行链，同时保证既有单轮 Gateway、Planner、Policy、Agent 和 memory 主链不回归。

## 关键风险

1. 历史槽位跨 store 或 session 泄漏。
2. 旧值覆盖用户本轮明确值。
3. 缺少订单号的退款请求误进入高风险动作。
4. memory 不可用时错误猜测上下文或阻断完整请求。
5. 对话轮次写入失败改变正常业务响应。
6. 新响应字段破坏既有聚合和序列化行为。
7. Redis 中的短期对话永久保留，或错误复用通用 session TTL 导致审批/长期时间线被连带删除。

## 分层测试策略

### 单元测试

- `ConversationContextResolverTest`：最近值补全、多个字段、显式值优先、空历史、异常降级、错误 metadata。
- `ConversationClarificationPolicyTest`：库存、订单、退款的所有缺失组合；菜品开放问答无需澄清。
- `ConversationTurnWriterTest`：请求/响应 metadata、内容截断、写入返回 false、RPC 异常。
- `ConversationMetricsServiceTest`：状态与解析结果使用稳定低基数 tag，不写入业务标识。
- `GatewayResponseTest`：新增字段 builder 与默认值兼容。

### Gateway 编排测试

- 澄清分支在 `RoutingAgent` 后短路，planner 与 event publisher 调用次数为 0。
- 历史订单号补全后继续既有规划与执行，响应标记 `CONTEXT_RESOLVED`。
- 正常、失败、审批、阻断与澄清响应均尝试写入一条对话轮次。

### Memory 集成测试

- `dialogue_turn` 写入后可按 store/session 倒序读取。
- 不同 store、不同 session 查询结果隔离。
- limit 生效，metadata 原样保留。
- Redis 模式下 `dialogue_turn` 只写专用 session ZSET，并设置/刷新正数 TTL。
- 审批和其他 memory type 仍写通用 tenant/session 时间线，不继承 dialogue-turn TTL。

### 回归测试

- `dish-common`、`dish-control-api`、`dish-gateway`、`dish-memory` 定向测试。
- 主微服务链编译。
- 既有 Phase 6 `dish-agent-dish,dish-memory` 跨模块回归。

## 关键场景

| 场景 | 预期 |
| --- | --- |
| 先查订单 12345，再说“帮我退掉，送太慢了” | 从同 session 补 orderId，继续退款治理链 |
| 先查订单 12345，后明确说“查订单 67890” | 使用 67890，不使用历史值 |
| 只说“查库存” | `NEEDS_CLARIFICATION`，缺 `dishName`，0 执行步骤 |
| 只说“退掉”且无历史 | 缺 `orderId`、`refundReason`，不执行 |
| memory RPC 异常但本轮字段完整 | 正常继续，context source 标记 unavailable |
| memory RPC 异常且本轮字段不完整 | 安全澄清 |
| 不同 session 有旧订单号 | 不补全 |
| Redis 续写同一 session 的 dialogue turn | 专用键 TTL 刷新，记录保持倒序可读 |
| Redis 写入 approval entry | 仍进入通用时间线，不设置 dialogue-turn TTL |

## Fixture 与环境

- 单元测试使用 fake `MemoryTimelineService` / `MemoryWriteService`，不依赖外部 Redis、Nacos、Dubbo 或 LLM。
- memory 集成测试沿用 in-memory storage 并在每例前清理静态状态。
- 生产 Redis、多实例一致性属于部署验证，不伪装成本地测试结果。

## 验证命令

```bash
mvn test -pl dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn test -pl dish-agent-dish,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
```

## 验收映射

- PRD 1/2/5：Resolver 与 memory isolation 测试。
- PRD 3/4/8：Policy 与 ChatExecution 短路测试。
- PRD 6：Writer 降级测试。
- PRD 7：GatewayResponse 与现有聚合回归。

## 已知延后项

- 真实 Redis 集群的多实例并发、故障切换和 TTL 行为在部署环境验证。
- 真实 LLM 对口语化意图和槽位抽取的质量不作为确定性上下文层的单元验收。
- 用户级跨 session 偏好与 summary 属于 Phase 8。
