# ADR-009：用户记忆采用 tenant-scoped subject identity

## 状态

Accepted — 2026-08-01

## 背景

Phase 8 需要跨 session 复用偏好，但现有系统只有 store/session。用 session 无法复用，用 store 聚合会混淆不同用户；平台也不应自行发明或认证会员身份。

## 决策

1. 用户记忆的最小主键为 tenant/store + subjectId。
2. subjectId 由可信入口显式提供；缺失时保持 session-only，不推断、不降级为共享画像。
3. `dish-memory` 拥有 profile、结构化 session summary、版本、TTL 与删除；Gateway 只校验、透传、装配，并在有效对话后提交确定性结构摘要。
4. profile 只接受结构化白名单偏好，不从自由文本推断敏感属性。
5. session summary 只保存意图、状态、轮次和来源，不保存原始对话或交易敏感字段，也不自动注入交易槽位。
6. 用户记忆删除会清除 subject profile 与 summary，但不复用 session/approval/knowledge 生命周期。

## 结果

- 跨 session 复用有明确身份与租户边界。
- 部署方必须保证 header 的真实性，但应用合同可独立测试。
- 无身份用户仍可完整使用 Phase 7 session 对话。

## 拒绝方案

- sessionId 作为用户：无法跨 session。
- storeId 作为用户：严重数据混淆。
- 新建 IAM/profile 微服务：超出当前阶段且复制上游身份职责。
