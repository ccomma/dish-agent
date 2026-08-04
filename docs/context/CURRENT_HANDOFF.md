# CURRENT_HANDOFF.md

当前状态：Phase 1-10 已全部实施、通过阶段验收并合并到 `main`，当前没有已批准的待执行 phase。

最近完成阶段：Phase 10 `平台化与评测体系`；阶段分支 `ccomma/phase-10-platform-evaluation`，合并提交 `9dcc4d8`。其后完成全仓代码审查加固，分支 `ccomma/code-review-optimization` 通过 `826b6ba` 合并到 `main`。

已交付范围：Agent release/rollout、tool catalog、evaluation observation/report、tenant store、Gateway control plane，以及 Phase 8 用户记忆治理和 Phase 9 知识图谱能力。最近加固覆盖用户记忆过期语义、图谱删除 trace 校验、质量报告 NOT_FOUND 语义和 Redis 历史载荷精确白名单兼容。

当前基线：`main` 已通过 `mvn test -s settings-test.xml` 全量测试；仓库工作流不再把 `langchain4j-enterprise` 视为默认失败模块。外部模型、Redis、Neo4j、Elasticsearch 的真实链路仍需部署环境显式提供。

后续开发：先读取 `docs/process/DEVELOPMENT_FLOW.md` 与路线图；新增需求必须重新完成产品探索和 `product-plan`，建立新的 PRD、技术设计、测试计划、实现计划与 handoff 后才能进入实现。

部署验证项：真实 Redis/Neo4j/Elasticsearch 的 ACL、TLS、集群一致性与性能，上游 IAM header 防伪，以及真实流量灰度/回滚演练。仓库内测试只证明 adapter 与降级合同，不代表这些外部环境已经验收。
