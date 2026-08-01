# CURRENT_HANDOFF.md

加载顺序：
1. `docs/phases/phase-08-memory-governance/HANDOFF.md`
2. Phase 8 PRD、技术设计、测试计划
3. `docs/process/DEVELOPMENT_FLOW.md`
4. 当前任务代码与测试
5. 必要时读取 ADR-009、DESIGN 和 roadmap

当前阶段：Phase 8 `用户级记忆与生命周期治理`，规划包已通过实施前 validation gate，进入 TDD 实施。

阶段目标：建立 tenant-scoped subject identity、结构化白名单偏好与 session summary、版本/TTL/删除治理；无 subject 时保持 session-only。

分支与提交策略：规划及实现分支 `ccomma/phase-08-memory-governance`，独立 worktree；小步提交推送；验收后合并 main，不强推。

当前已完成：Phase 7 与生命周期修复已通过 `3deda34` / `1e5c584` 合并到 main；Phase 8 PRD、技术设计、测试计划、phase package 与 ADR-009 已建立。

范围：subject 透传、profile CRUD、有效对话 summary、聊天 profile 装配、Redis/in-memory 生命周期、指标与回归。

非范围：身份认证、自由文本画像、敏感属性、推荐、跨 tenant 合并、Phase 9 图谱。

关键文档：`docs/phases/phase-08-memory-governance/`、`docs/prd/phase-08-memory-governance.md`、`docs/technical/phase-08-memory-governance-technical-design.md`、`docs/testing/phase-08-memory-governance-test-plan.md`、`docs/adr/ADR-009-tenant-scoped-subject-memory.md`。

文件归属：Gateway 只经 control-api 调 memory；`dish-memory` 拥有 profile、summary 真相和生命周期；Agent 不直接读存储；不要改 Phase 7 session 澄清规则。

验证命令：
```bash
mvn test -pl dish-common,dish-control-api,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
```

下一步：按 IMPLEMENTATION_PLAN TDD；实施后用 product-validate 再次拷打实现与合同一致性。

上下文预算：默认只加载本 handoff、Phase 8 planning stack、ADR-009 和相关代码。
