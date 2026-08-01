# Phase 7 PRD：智能对话引擎

## 阶段目标

在不削弱现有 Gateway、Control Plane、Agent Cluster 与审批边界的前提下，让同一会话中的省略表达、模糊指代和关键参数缺失能够被稳定承接；当上下文不足时，系统必须先澄清，再进入规划、策略与业务执行。

## 问题与机会

当前主链每次只依据本轮输入做意图和参数抽取。用户先说“查一下订单 12345”，再说“帮我退掉，送太慢了”时，第二轮无法可靠复用订单号；用户只说“查库存”时，系统也可能在缺少菜品名的情况下继续执行。对餐饮 SaaS 来说，这会造成体验割裂，甚至把不完整上下文带入高风险动作。

## 用户与消费者

- 顾客、服务员和店长：能用自然的多轮表达完成菜品、库存、订单和退款请求。
- 运营与客服：能从响应和 trace 中判断本轮是否发生上下文补全或澄清。
- Gateway、Planner、Policy 与业务 Agent：只接收已经完成会话解析的 `AgentContext`。

## 范围

- 在同一租户、同一 session 内持久化最近对话轮次。
- 从最近轮次补全 `dishName`、`orderId`、`refundReason`，且只补当前请求缺失的字段。
- 为库存查询、订单查询和退款申请定义确定性的必填槽位。
- 上下文仍不足时返回结构化澄清响应，不创建 execution graph、不调用 planner、policy 或业务 Agent。
- 在正常完成、失败、策略阻断、等待审批和澄清时记录本轮事实。
- 对 memory 读写失败采用安全、可观测、非静默的降级。

## 非范围

- 用户级跨 session 画像与长期偏好，留给 Phase 8。
- LLM 生成式 session summary、情绪识别或人格化对话。
- 跨门店、跨租户上下文继承。
- 动态执行图、并行 fan-out 和通用 fallback graph。
- 替代下游订单、退款或库存系统的业务校验。

## 关键工作流

1. 用户提交消息，Gateway 生成或复用 session，并完成当前轮意图与参数抽取。
2. Gateway 从 `dish-memory` 读取同租户、同 session 的最近 `dialogue_turn`。
3. 解析层只对缺失槽位进行最近值补全，并记录补全来源。
4. 若当前意图的必填槽位仍缺失，返回 `NEEDS_CLARIFICATION` 和缺失字段列表。
5. 否则进入现有 `planner -> policy -> agent -> response` 主链。
6. Gateway 将用户输入、解析结果、最终状态和响应摘要写回短期会话记忆。

## 需求

1. 上下文查询必须同时受 `tenantId/storeId` 和 `sessionId` 约束。
2. 只能补全当前抽取结果为空的字段，不得覆盖用户本轮明确提供的值。
3. `QUERY_INVENTORY` 必须有 `dishName`；`QUERY_ORDER` 必须有 `orderId`；`CREATE_REFUND` 必须有 `orderId` 和 `refundReason`。
4. 澄清响应必须包含稳定状态码、面向用户的提问、缺失槽位、sessionId 和 traceId。
5. memory 查询失败时不得猜测历史上下文；需要关键槽位的请求必须转为澄清。
6. memory 写入失败不得改变已经完成的业务结果，但必须记录 warning 并保留 traceId。
7. 正常单轮请求与既有公共 API 保持兼容；新增响应字段采用向后兼容的可选语义。
8. 澄清请求不得创建 execution graph 或调用任何业务 Agent。
9. 澄清、上下文补全和 memory 降级必须有低基数指标与 trace 日志，不得把业务标识写入 metric tag。
10. `dialogue_turn` 必须使用独立、可配置的短期保留周期；生产 Redis 中不得因复用通用时间线而永久保留，也不得通过给混合时间线整体过期而误删审批或长期记录。

## 验收标准

- “查订单 12345”之后输入“帮我退掉，送太慢了”，第二轮能复用订单号并进入原有退款治理链。
- “查一下库存”返回需要菜品名的澄清，执行步骤数为 0。
- 本轮明确提供的新订单号或菜品名优先于历史值。
- 不同 session 或不同 store 的对话数据不能互相补全。
- memory 服务不可用时，关键槽位缺失请求安全澄清，完整请求仍可继续执行。
- Redis 模式下 `dialogue_turn` 使用专用 session 时间线并设置默认 12 小时 TTL，续写时刷新 TTL；通用审批与长期时间线不受该 TTL 影响。
- Gateway 定向测试、相关跨模块测试和主微服务链编译通过。

## 依赖与假设

- Phase 6 已提供统一 `dish-memory` 读取入口和稳定检索底座。
- `MemoryTimelineService` 与 `MemoryWriteService` 是 Gateway 可依赖的唯一会话事实入口。
- Redis 被视为生产多实例会话存储；本地 in-memory 模式仅用于开发与测试。对话轮次 TTL 由 `dish-memory` 自己配置和执行，不跨服务读取 Gateway 配置。
