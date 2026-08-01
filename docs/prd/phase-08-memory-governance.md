# Phase 8 PRD：用户级记忆与生命周期治理

## 阶段目标

在保持 tenant 隔离和 Phase 7 session 安全边界的前提下，引入显式 subject identity、跨 session 用户偏好、可追踪 summary 与删除/过期能力，使记忆可以复用但不会因身份缺失、来源不明或无法清理而成为风险。

## 问题与机会

当前系统只有 store/session 边界，没有稳定用户身份。直接跨 session 聚合会把同一门店的不同顾客混为一人。现有 memory write 也缺少用户级版本、来源与删除合同，无法安全支持偏好承接、复购提示或隐私清理。

## 用户与消费者

- 顾客、会员与服务员：在明确身份下复用稳定偏好，并能要求清除。
- 运营与客服：查看偏好来源、更新时间和有效期，不读取无边界用户数据。
- Gateway：校验 tenant-scoped subject identity，读取用户记忆投影。
- `dish-memory`：拥有用户记忆事实、投影、版本与生命周期。

## 范围

- HTTP 入口支持可选 `X-Subject-Id`，并透传到 `AgentContext`；subject 缺失时只使用 session memory。
- 用户记忆键必须同时包含 tenant/store 与 subjectId。
- 建立 `USER_PROFILE` 记忆层，并分别定义显式偏好档案与结构化 session summary 的版本化合同。
- 只从明确、允许持久化的结构化事实更新 profile；不把整段聊天自动提升为长期画像。
- 每次有效对话结果只沉淀 `sessionId`、最后意图、会话状态、轮次和来源 trace 等结构化摘要；不保存原始对话、订单号、退款原因或模型自由文本。
- 提供读取和按 subject 删除的 Dubbo 合同；删除应幂等并清除投影与索引。
- 配置 TTL、最大字段长度、允许字段白名单、低基数指标和 trace 日志。

## 非范围

- 生物识别、匿名身份关联、跨租户/跨门店合并。
- 从自由文本自动推断敏感属性。
- 推荐算法、营销自动触达和 Phase 9 图谱能力。
- 替代上游 IAM、会员或 CRM 的身份认证。

## 关键工作流

1. 可信入口携带 storeId、sessionId 与可选 subjectId。
2. Gateway 保持 subjectId 透传；缺失时不猜测。
3. `dish-memory` 以 tenant + subjectId 读取版本化 profile 投影。
4. 允许的显式偏好写入后原子更新事实与投影，并刷新 TTL。
5. 删除请求按 tenant + subjectId 幂等清除用户级记忆，不删除 session、审批或长期知识。

## 需求

1. subjectId 必须非空、长度受限且不能作为 metric tag；身份认证责任留给部署入口。
2. tenantId 与 subjectId 是用户记忆的联合边界，任何一项缺失都不得读写用户画像。
3. 当前请求显式值优先；用户级偏好不得自动覆盖订单号、退款原因等交易槽位。
4. profile 与 session summary 分别采用单调版本和来源 trace/session，可观测且可审计；summary 不得反向覆盖交易槽位或用户偏好。
5. 删除操作幂等，失败可重试，并清除该 subject 的 profile、summary 与 summary 索引，不能误删其他 subject 或其他 memory layer。
6. Redis 为生产默认实现，本地实现用于确定性测试；外部集群地址提供后可直接接入。
7. 用户级读取失败不阻断既有 session 对话与业务执行。

## 验收标准

- 同一 store + subject 的不同 session 能读取已明确保存的非敏感偏好。
- 相同 subjectId 在不同 store 下完全隔离；无 subjectId 时不发生用户级读写。
- 删除一个 subject 后读取为空，重复删除成功，其他 subject/session/approval 数据不受影响。
- profile 版本递增并保留来源；TTL 写入/刷新有存储合同测试。
- 同一 subject 的有效对话可形成结构化 session summary；无 subject、失败响应和敏感自由文本不会沉淀。
- Gateway、memory 定向测试和主微服务链编译通过。

## 依赖与假设

- Phase 7 已提供安全的 session 对话与短期 TTL。
- 上游网关/IAM 对 `X-Subject-Id` 的真实性负责；本项目只做格式、范围与透传。
- 允许字段白名单先覆盖餐饮偏好（如辣度、忌口、常用菜品），敏感属性默认拒绝。
