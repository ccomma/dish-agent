# Phase 7 交接文档

加载顺序：
1. `docs/process/DEVELOPMENT_FLOW.md`
2. `docs/prd/phase-07-conversation-engine.md`
3. `docs/technical/phase-07-conversation-engine-technical-design.md`
4. `docs/testing/phase-07-conversation-engine-test-plan.md`
5. `docs/phases/phase-07-conversation-engine/IMPLEMENTATION_PLAN.md`

当前阶段：
Phase 7 `智能对话引擎` 已完成实现、阶段验证并合并到 `main`，阶段关闭。

阶段目标：
让同一会话中的业务槽位可以被确定性承接；上下文不足时先澄清，再进入 planner、policy 和 Agent 执行。

分支与提交策略：
- Phase 分支：`phase-07-conversation-engine`
- 从已同步的 `main` 创建独立 worktree
- 按里程碑小步提交并推送；不强推

范围：
- Gateway 对话上下文解析与澄清门
- 短期 `dialogue_turn` 持久化
- 结构化 conversation 状态
- tenant/session 隔离、失败降级与回归证据

非范围：
- 跨 session 用户画像和长期偏好
- 新建 conversation 微服务
- LLM history prompt、情绪识别和人格化
- 动态执行图与通用 Agentic orchestration

关键文档：
- PRD：`docs/prd/phase-07-conversation-engine.md`
- 技术设计：`docs/technical/phase-07-conversation-engine-technical-design.md`
- 测试计划：`docs/testing/phase-07-conversation-engine-test-plan.md`
- 实现计划：`docs/phases/phase-07-conversation-engine/IMPLEMENTATION_PLAN.md`
- 验收：`docs/phases/phase-07-conversation-engine/ACCEPTANCE.md`
- 决策：`docs/adr/ADR-008-conversation-context-ownership.md`

文件归属与避免项：
- 对话决策属于 `dish-gateway`，会话事实属于 `dish-memory`
- Gateway 只能经 `dish-control-api` 访问 memory
- 不修改 Phase 6 已关闭范围
- 不把用户级记忆提前并入 Phase 7

验证命令：
```bash
mvn test -pl dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn test -pl dish-agent-dish,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
```

完成证据：
- 实现提交：`4d07f1d`
- 验收提交：`795b61a`
- 合并提交：`3deda34`
- Gateway 47 tests、dish-memory 67 tests、dish-agent-dish 5 tests，均为 0 failure / 0 error
- 10 模块主微服务链编译成功
- 仓库全量测试的核心模块均成功；历史示例模块 `langchain4j-enterprise` 因缺少本地 `config.properties` 仍有 22 个既存错误

下一步：
1. Phase 8 开始前重新建立规划包，不直接进入代码实现
2. Phase 8 接管跨 session 用户画像、偏好、summary 与生命周期治理

上下文预算规则：
默认只加载本 handoff、Phase 7 PRD/技术设计/测试计划/实现计划和当前任务代码；出现跨阶段边界冲突时才回读 roadmap、DESIGN 或 ADR。
