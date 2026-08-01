# Phase 8 实现计划

## 执行目标

在不破坏 Phase 7 session 主链的前提下交付可隔离、可版本化、可过期、可删除的用户偏好投影与结构化 session summary。

## 前置条件

- Phase 7 已合并且生命周期修复位于 `main`。
- Phase 8 PRD、技术设计、测试计划与 ADR-009 一致。
- `product-validate` 给出可执行结论。

## M1：身份与 RPC 合同

- [x] TDD 增加 `AgentContext.subjectId/userPreferences` 并保持 copy/API 兼容。
- [x] 新建 user-memory DTO 与 `UserMemoryService`。
- [x] 固定 validation、结果状态和不可变集合语义。

## M2：profile 存储与治理

- [x] TDD 实现 preference 白名单与长度限制。
- [x] 实现 in-memory/Redis tenant+subject storage、版本冲突、TTL 与 codec。
- [x] 实现 profile 与 summary/index 的 get/upsert/delete，删除幂等且不触碰其他 memory layer。

## M3：Gateway 接入

- [x] HTTP 支持 `X-Subject-Id` 并严格校验。
- [x] 增加显式 profile CRUD 门面。
- [x] routing 后读取 profile 并装配上下文；无 subject 不调用，失败非阻断。
- [x] 有效对话结果后更新结构化 summary；无 subject、失败结果或 RPC 异常保持非阻断。
- [x] 增加低基数指标与 trace 日志。

## M4：验证与关闭

- [x] 跑定向测试、Phase 6/7 回归和主线编译。
- [x] 使用 `product-validate` 拷打已实现合同并修复。
- [x] 更新 README、DESIGN、roadmap、HANDOFF、ACCEPTANCE。
- [x] 提交、推送、合并 main 并在合并结果复验。

## 协调说明

- 先建身份和 RPC，再写 storage，最后接 Gateway。
- 每个业务行为遵循 red-green-refactor。
- 不从聊天文本自动写画像，不把 profile 偏好映射为交易槽位。

## 完成标准

- PRD 验收均有自动化证据或明确部署项。
- subject/tenant/version/TTL/profile+summary delete 边界通过测试。
- 阶段分支推送并合并到 main，文档反映真实证据。
