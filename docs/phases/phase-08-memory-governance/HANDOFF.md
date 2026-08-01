# Phase 8 交接文档

加载顺序：
1. `docs/process/DEVELOPMENT_FLOW.md`
2. `docs/prd/phase-08-memory-governance.md`
3. `docs/technical/phase-08-memory-governance-technical-design.md`
4. `docs/testing/phase-08-memory-governance-test-plan.md`
5. `docs/phases/phase-08-memory-governance/IMPLEMENTATION_PLAN.md`

阶段状态：Phase 8 `用户级记忆与生命周期治理` 已完成，阶段提交 `5ccac05`、`d767260`，通过 `3fb9a00` 合并到 `main`。

阶段目标：建立 tenant-scoped subject identity、版本化白名单偏好、结构化 session summary、TTL 和幂等删除；无 subject 时保持 session-only。

分支与提交策略：`ccomma/phase-08-memory-governance`；独立 worktree，小步提交推送，不强推；验收后合并 `main`。

范围：subject 透传、用户 profile CRUD、有效对话的结构化 summary、聊天投影装配、Redis/in-memory 生命周期、观测与回归。

非范围：身份认证、自由文本画像、敏感属性推断、推荐算法、跨 tenant 合并。

关键制品：Phase 8 PRD、技术设计、测试计划、ADR-009、实现计划与验收记录。

文件归属：Gateway 只依赖 `dish-control-api`；profile、summary 真相与生命周期属于 `dish-memory`；不要修改 Phase 7 session 决策边界。

验证命令：
```bash
mvn test -pl dish-common,dish-control-api,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
```

后续：本阶段只保留为历史交接入口；新增用户记忆能力必须进入新的 phase planning。

上下文预算：默认只加载本 handoff、Phase 8 三件套、ADR-009 和相关代码。
