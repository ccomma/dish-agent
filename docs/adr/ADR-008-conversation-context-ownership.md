# ADR-008：Gateway 拥有对话上下文决策，dish-memory 拥有会话事实

## 状态

Accepted — 2026-08-01

## 背景

Phase 7 需要支持多轮省略、指代与关键参数澄清。若把完整历史直接交给 LLM，行为难以审计；若让各业务 Agent 自行读取 memory，会形成多套上下文真相；若新建独立微服务，则在当前职责规模下引入不必要的部署和 RPC 成本。

## 决策

1. Gateway 在 routing 后、planner 前拥有对话上下文解析与澄清决策。
2. `dish-memory` 只通过 `dish-control-api` 暴露的 `MemoryTimelineService` / `MemoryWriteService` 保存和读取会话事实。
3. 业务 Agent、Planner 与 Policy 只消费已经解析的 `AgentContext`，不自行回溯会话历史。
4. 关键业务槽位采用确定性规则；memory 不可用或上下文不足时安全澄清。
5. 用户级跨 session 记忆不在本决策范围内。
6. `dialogue_turn` 的保留生命周期由 `dish-memory` 管理：Redis 使用专用 session 时间线和正数 TTL，不复用混有审批/长期事实的通用时间线生命周期。

## 结果

- 对话补全可测试、可解释，并保持租户/session 隔离。
- Gateway 增加少量编排职责，但不依赖 `dish-memory` 实现模块。
- 后续可以替换解析策略，而无需改变 memory 存储或业务 Agent。
- 澄清成为 planner 和业务执行之前的安全门。
- 短期对话不会因通用时间线缺少 TTL 而永久保留，也不会因整体过期通用时间线而误删其他层记录。

## 拒绝方案

- 独立 conversation 微服务：当前成本高于收益。
- 全历史 LLM prompt：不可确定且难以安全验收。
- Agent 自治读取 memory：破坏统一编排和记忆边界。
