# Phase 7 技术设计：智能对话引擎

## 设计目标与范围

在 Gateway 增加一个位于 routing 与 planner 之间的对话上下文解析层。它读取 `dish-memory` 中最近的会话轮次，确定性补全业务槽位，并在信息不足时阻断后续执行。该层不改变 Agent 间通信方式，不让 Agent 直接访问存储，也不替代 policy / approval。

## 需求映射

| PRD 要求 | 技术落点 |
| --- | --- |
| 同 session 上下文承接 | `ConversationContextResolver` + `MemoryTimelineService` |
| 关键槽位澄清 | `ConversationClarificationPolicy` |
| 轮次持久化 | `ConversationTurnWriter` + `MemoryWriteService` |
| 结构化对话状态 | `GatewayResponse` 增量字段 |
| 不完整请求不执行 | `ChatExecutionServiceImpl` 在 planning 前短路 |
| 失败安全降级 | 解析器返回 unavailable 状态，澄清策略按当前上下文判断 |

## 架构变化

```text
HTTP /api/chat/process
  -> ChatExecutionServiceImpl
     -> RoutingAgent（本轮意图与参数）
     -> ConversationContextResolver
        -> MemoryTimelineService（同 store + session 最近 dialogue_turn）
        -> 补全缺失槽位，保留本轮显式值
     -> ConversationClarificationPolicy
        -> 缺关键槽位：NEEDS_CLARIFICATION，停止
        -> 上下文完整：沿用 planner -> policy -> agent
     -> ConversationTurnWriter
        -> MemoryWriteService（SHORT_TERM_SESSION / dialogue_turn）
```

Gateway 仍只依赖 `dish-control-api`。`dish-memory` 负责事实存取，不承担对话决策；Planner、Policy 和 Agent 只消费解析后的 `AgentContext`。

## 组件职责

### `ConversationContextResolver`

- 输入：`RoutingDecision`、traceId。
- 查询最近 12 条 `SHORT_TERM_SESSION/dialogue_turn`。
- 从 entry metadata 中按时间倒序读取当前意图域需要的槽位：菜品意图只恢复 `dishName`，订单意图只恢复 `orderId`，退款意图只恢复 `orderId` / `refundReason`。
- 只填充当前值为空的字段；当前轮显式值永远优先。
- 输出新的 `RoutingDecision`，并在 metadata 中记录 `contextResolved`、`resolvedSlots`、`contextSource`。
- 读取异常不抛向主链，返回 `UNAVAILABLE` 结果，由澄清策略按当前请求决定是否继续。

### `ConversationClarificationPolicy`

- `QUERY_INVENTORY`：缺 `dishName` 时澄清。
- `QUERY_ORDER`：缺 `orderId` 时澄清。
- `CREATE_REFUND`：缺 `orderId` 或 `refundReason` 时澄清。
- 其他意图不新增硬性槽位，避免把“推荐菜”等合法开放问题误判为不完整。
- 输出 `ClarificationDecision`，包含是否需要澄清、缺失槽位与用户提示。

### `ConversationTurnWriter`

- 每个有效 HTTP 请求最多写一条 `dialogue_turn`。
- content 保存受限长度的用户输入与响应摘要；metadata 保存意图、业务槽位、对话状态、成功标记、planId 和 traceId。
- 写入失败只记 warning，不覆盖已生成的响应。
- 澄清轮也写入，以便后续轮次继续使用同一 session。

### `ConversationMetricsService`

- 使用 Micrometer 记录对话入口结果，不把澄清伪装成 execution graph。
- `dish.conversation.requests.total{state=...}` 区分 completed、context_resolved、needs_clarification、failed、waiting_approval、blocked。
- `dish.conversation.context.total{outcome=resolved|empty|unavailable}` 记录上下文解析结果。
- 指标不得包含 sessionId、orderId、dishName 等高基数字段。

## 接口与数据合同

`GatewayResponse` 增加：

- `conversationState`：`COMPLETED`、`CONTEXT_RESOLVED`、`NEEDS_CLARIFICATION`、`FAILED`、`WAITING_APPROVAL`、`BLOCKED`。
- `missingSlots`：需要澄清的稳定字段名列表。
- `contextResolved`：是否使用了历史会话槽位。
- `resolvedSlots`：本轮从历史补全的字段名列表。

`dialogue_turn` metadata：

```text
intent, dishName, orderId, refundReason,
conversationState, success, contextResolved, resolvedSlots,
planId, traceId, sessionId, storeId
```

不新增跨模块 RPC；复用 `MemoryTimelineService` 和 `MemoryWriteService`。

## 状态与生命周期

- Redis session 负责门店绑定，memory timeline 负责轮次事实。两者默认都为 12 小时，但分别由所属服务配置，避免跨服务配置耦合。
- `dialogue_turn` 在 Redis 使用专用 session ZSET：`dish:memory:{tenantId}:session:{sessionId}:dialogue-turns`，写入后设置并刷新 `memory.short-term.dialogue-turn-ttl`。
- 专用键不进入混合 tenant/session 时间线，避免永久保留对话正文，也避免对通用时间线设置 TTL 后误删审批或长期记录。
- 查询必须携带 storeId 作为 tenantId，并携带 sessionId。
- 最近轮次数默认 12，可通过 `conversation.context.max-turns` 配置，限制反序列化与错误承接范围。
- Phase 7 不做用户级跨 session 迁移。

## 失败模式与恢复

| 失败 | 行为 |
| --- | --- |
| timeline RPC 失败 | 不使用历史；完整当前请求继续，缺槽位请求澄清 |
| timeline 返回空 | 同上，不视为系统失败 |
| entry metadata 类型异常 | 跳过该字段，继续扫描更早轮次 |
| turn write RPC 失败 | 保留业务响应，warning 带 sessionId/traceId |
| dialogue turn TTL 配置为零或负数 | 拒绝启动/写入配置，避免意外永久保留 |
| 用户本轮值与历史冲突 | 使用本轮值，不产生冲突错误 |
| 澄清请求 | 不调用 planner、policy、Agent，不创建 execution graph |

## 可观测、安全与运行约束

- 日志记录 `conversationState`、`resolvedSlots`、sessionId、traceId，不记录完整敏感对话正文。
- 澄清不创建 execution graph；其审计证据由短期 `dialogue_turn`、trace 日志和低基数 conversation metrics 组成。
- tenant/store 和 session 双重过滤是强制边界。
- 订单号只在同 session 短期记忆中承接；不提升为长期知识。
- Redis 是生产默认外部中间件；未配置时的 in-memory 行为只作为本地可运行降级。
- `MEMORY_DIALOGUE_TURN_TTL` 默认 `12h`；生产环境可按隐私和容量政策缩短，但不得关闭过期。
- 不增加 LLM 调用，避免上下文解析引入新的成本和非确定性。

## 测试影响

- Resolver 单元测试：补全、显式值优先、跨 session 隔离、RPC 失败。
- Policy 单元测试：每个必填槽位组合与开放意图。
- Writer 单元测试：合同字段、截断、写失败不抛出。
- Chat 主链测试：澄清短路、上下文补全后继续、轮次写入。
- Memory 集成测试：`dialogue_turn` 时间线按 tenant/session 隔离且倒序返回。
- Redis 存储合同测试：对话轮次只进入专用键、TTL 被设置/刷新，审批和其他时间线仍走原键且不继承该 TTL。

## 取舍与拒绝方案

- 拒绝独立 conversation 微服务：当前职责不足以抵消新增部署和 RPC 成本。
- 拒绝把完整历史拼入 LLM：难以审计、测试和保证高风险动作安全。
- 拒绝 Agent 自行读取 memory：会破坏 Gateway 编排和统一记忆入口约束。
- 选择确定性槽位补全：覆盖当前业务样板，保持可解释，并为未来可替换解析器留下独立组件边界。
