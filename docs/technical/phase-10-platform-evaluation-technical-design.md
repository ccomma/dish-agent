# Phase 10 技术设计：平台化与评测体系

`dish-control-api` 定义 `PlatformGovernanceService` 与 DTO；`dish-memory` 持久化 release/tool/evaluation 事实；Gateway 只提供 HTTP 门面和版本解析装配。Agent 不直连存储。

Gateway 写门面要求 `X-Operator-Id` 与包含 `platform-admin` 的 `X-Operator-Roles`；部署入口负责 header 防伪，应用负责格式、角色和 trace 审计。所有 mutation 带 expectedVersion。回滚复用 activate 合同选择上一已登记版本，不建立第二条发布生命周期。

核心模型：`AgentRelease`、`ToolRegistration`、`EvaluationRun`、`EvaluationObservation`、`QualityReport`。release 状态 DRAFT/ACTIVE/FROZEN/RETIRED；rollout 0-100。灰度桶为 SHA-256(tenantId + subject/session + agentName) 的稳定 0-99，不使用随机数。工具风险 LOW/MEDIUM/HIGH，只有 ENABLED 且 allowlist 包含 agent 才可解析。

评测 observation 只保存 caseId、expected/actual intent、success、latencyMs、traceId；报告计算 successRate、intentAccuracy、p95Latency、sampleSize。datasetVersion/runId 不可静默覆盖；报告不存在时返回非成功 `NOT_FOUND`，不以 `OK + null` 混淆查询语义。

存储 seam 为 `PlatformGovernanceStore`；默认 in-memory，`memory.mode=redis` 时使用 `dish:platform:{tenant}:...` key 与版本化 codec，release sequence 使用 Redis INCR，runId 使用 SETNX。真实生产流量切换必须由部署系统调用 activate/resolve 合同，本阶段不自动改流量；Redis 多实例 expectedVersion 原子 CAS 仍属于真实集群部署验收。
