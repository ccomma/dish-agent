# Phase 8 技术设计：用户级记忆与生命周期治理

## 设计目标与范围

在 `dish-control-api` 增加稳定用户记忆合同，由 `dish-memory` 保存 tenant-scoped profile 投影；Gateway 负责可信 subjectId 的格式校验、HTTP 门面和聊天上下文装配。缺失 subjectId 时完全保持 Phase 7 session-only 行为。

## 需求映射

| 需求 | 技术落点 |
| --- | --- |
| 稳定身份边界 | `X-Subject-Id` → `AgentContext.subjectId` |
| 结构化偏好写入 | `UserMemoryService.upsert` + 白名单策略 |
| 跨 session 读取 | tenant + subject Redis/profile storage |
| 会话摘要 | `UserMemoryService.upsertSessionSummary` + bounded structured fields |
| 删除与过期 | `UserMemoryService.delete` + profile/summary dedicated TTL |
| 非阻断接入 | `UserMemoryContextResolver` 降级为空投影 |

## 架构与模块变化

```text
HTTP X-Store-Id + X-Subject-Id
  -> dish-gateway
     -> UserMemoryController（显式 CRUD）
     -> ChatExecutionService（routing 后读取 profile）
        -> 有效结果后异步式降级写入 structured session summary
        -> UserMemoryService (dish-control-api)
           -> dish-memory UserMemoryStorage
              -> Redis / in-memory
```

Gateway 仍只依赖 `dish-control-api`。`dish-memory` 是用户记忆真相 owner；上游 IAM/反向代理负责 subject 身份真实性。

## 接口与数据合同

- `UserMemoryProfileRequest(tenantId, subjectId, sessionId, preferences, expectedVersion, traceId)`
- `UserMemoryProfileQuery(tenantId, subjectId, traceId)`
- `UserMemoryProfile(tenantId, subjectId, preferences, version, sourceSessionId, sourceTraceId, updatedAt, expiresAt)`
- `UserMemoryDeleteRequest(tenantId, subjectId, traceId)`
- `UserSessionSummaryUpsertRequest(tenantId, subjectId, sessionId, lastIntent, conversationState, turnCount, expectedVersion, traceId)`
- `UserSessionSummaryQuery(tenantId, subjectId, limit, traceId)`
- `UserSessionSummary(tenantId, subjectId, sessionId, lastIntent, conversationState, turnCount, version, sourceTraceId, updatedAt, expiresAt)`
- `UserMemoryService#getProfile/upsertProfile/listSessionSummaries/upsertSessionSummary/deleteUserMemory`

偏好字段初始白名单：`spiceLevel`、`dietaryRestrictions`、`favoriteDishes`。值统一为受限字符串列表；单字段、条数和字符长度均有上限。`expectedVersion` 支持乐观并发；首次写入为 1，冲突返回非成功结果而非覆盖。

`AgentContext` 增加 `subjectId` 与只读 `userPreferences`。这些字段不进入 metric tag，也不得覆盖订单号、退款原因等交易字段。

session summary 由 Gateway 在一次对话得到有效业务结果后，以既有路由意图和会话状态确定性更新。它不调用模型做摘要，不包含原始消息、回复、订单号、退款原因或菜品自由文本；写入失败仅记为 unavailable，不改变本次对话结果。summary 只供后续连续性查询与运维审计，Phase 8 不把它注入交易槽位。

## 状态、存储与生命周期

- Redis key：`dish:memory:{tenantId}:subject:{subjectId}:profile`。
- summary key：`dish:memory:{tenantId}:subject:{subjectId}:summary:{sessionId}`；索引 key：`dish:memory:{tenantId}:subject:{subjectId}:summaries`。
- value 使用带 `schemaVersion` 的 JSON codec；迁移期只通过类型白名单、深度、引用数和载荷大小过滤器读取历史 Base64 Java 序列化值，新写入不再产生原生序列化载荷。每次成功 upsert 刷新 `memory.user-profile.ttl`，默认 90d，必须为正。
- summary 与索引使用 `memory.user-summary.ttl`，默认 30d；索引只保存受限数量的 sessionId，并在读取时过滤不存在或过期的 summary。
- in-memory 实现使用相同联合 key 和可注入时钟，列表与按 session 读取都会清理过期记录；过期后同 session 可按首次版本重新建立 summary。
- delete 清除该 subject 的 profile、summary 与 summary 索引，幂等返回成功，不触碰 session timeline、approval、runtime 或 long-term knowledge。
- subjectId 仅允许 `[A-Za-z0-9._:-]`，最大 128 字符；日志只记录 hash/是否存在，不记录原值。

## 失败与恢复

| 失败 | 行为 |
| --- | --- |
| subject/store 缺失或格式非法 | HTTP 400 / RPC 拒绝，不访问存储 |
| profile read RPC 失败 | 聊天继续，记录 unavailable 指标 |
| summary write RPC 失败 | 对话结果保持成功，记录 unavailable 指标并允许后续轮次重建 |
| expectedVersion 冲突 | 单实例/本地模式返回 conflict；Redis 多实例原子 CAS 留给真实集群部署验证，不宣称已完成 |
| Redis 写失败 | 不返回伪成功；不修改已有投影 |
| delete 重试 | 幂等成功 |
| codec 不兼容 | 返回 unavailable 并告警，不猜测数据 |

## 可观测、安全与运行约束

- 指标：`dish.memory.user_memory.operations.total{operation,outcome}`，标签只用枚举。
- traceId 继续通过 HTTP/Dubbo/MDC 透传。
- profile 内容不写日志；subjectId 不进入指标。
- 写入端白名单与长度限制是服务端强制合同，不依赖 UI。
- 真实 Redis 的 ACL、TLS、备份与清理延迟属于部署验收。

## 测试影响

- common：subjectId/preferences copy builder 与序列化兼容。
- control-api：模型不可变性和合同编译。
- memory：profile/summary 隔离、版本冲突、TTL、白名单、索引清理、幂等删除、过期。
- gateway：header 校验、CRUD 门面、无 subject 不读写、读取/summary 写入失败降级、跨 session profile 注入。
- 回归：Phase 7 session context、approval、Phase 6 retrieval 不变。

## 取舍与拒绝方案

- 拒绝用 sessionId 代替 subjectId：无法跨 session 且会混淆身份。
- 拒绝按 store 聚合画像：会造成同门店用户数据泄漏。
- 拒绝自由文本自动画像：不可解释且可能推断敏感属性。
- 拒绝新建 profile 微服务：当前规模由 `dish-memory` owner 承担更一致。
