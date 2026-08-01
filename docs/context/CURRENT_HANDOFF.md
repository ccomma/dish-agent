# CURRENT_HANDOFF.md

加载顺序：
1. `docs/phases/phase-07-conversation-engine/HANDOFF.md`
2. 当前阶段配套文档：
   `docs/prd/phase-07-conversation-engine.md`
   `docs/technical/phase-07-conversation-engine-technical-design.md`
   `docs/testing/phase-07-conversation-engine-test-plan.md`
3. `docs/process/DEVELOPMENT_FLOW.md`
4. 当前任务相关代码与测试
5. 需要长期边界或阶段顺序时再读取 `DESIGN.md` 与 roadmap

当前阶段：
Phase 7 `智能对话引擎`。规划包已建立，下一步从干净 `main` 创建 `phase-07-conversation-engine` 分支并按 TDD 开始实现。

阶段目标：
在 routing 与 planner 之间建立确定性的会话上下文解析与澄清门，让同 session 的菜品、订单和退款参数可以被安全承接；上下文不足时不得进入业务执行。

分支与提交策略：
- 规划基线：`main`
- 实现分支：`phase-07-conversation-engine`
- 使用独立 worktree；按里程碑小步提交并推送，不强推
- 阶段关闭后合并到 `main`，保留 phase 分支作为证据

当前已完成：
- Phase 6 已通过 `8719696` 合并，收尾文档提交为 `d811d16`
- Phase 7 PRD、技术设计、测试计划、HANDOFF、IMPLEMENTATION_PLAN、ACCEPTANCE 与 ADR-008 已建立
- 对话上下文 owner 已固定：Gateway 决策，`dish-memory` 保存事实，Agent 不直接读取存储

本阶段范围：
- 同 store / session 最近轮次的槽位补全
- 库存、订单、退款请求的确定性澄清规则
- 结构化 conversation state 与对话轮次持久化
- memory 失败降级、隔离测试、回归与验收证据

非范围：
- Phase 8 的用户级跨 session 画像、偏好与 summary
- 独立 conversation 微服务
- 全历史 LLM prompt、情绪识别或人格化
- 动态执行图和通用 Agentic orchestration

关键文档：
- `docs/phases/phase-07-conversation-engine/HANDOFF.md`
- `docs/prd/phase-07-conversation-engine.md`
- `docs/technical/phase-07-conversation-engine-technical-design.md`
- `docs/testing/phase-07-conversation-engine-test-plan.md`
- `docs/phases/phase-07-conversation-engine/IMPLEMENTATION_PLAN.md`
- `docs/phases/phase-07-conversation-engine/ACCEPTANCE.md`
- `docs/adr/ADR-008-conversation-context-ownership.md`

文件归属与避免项：
- Gateway 只依赖 `dish-control-api`，不直接依赖 `dish-memory` 实现
- 所有 memory 读写仍走 Dubbo 契约，Agent 不直接访问 Redis
- 不回写 Phase 6 已关闭边界
- 澄清必须发生在 planner、policy 和业务 Agent 之前

验证命令：
```bash
mvn test -pl dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn test -pl dish-agent-dish,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
```

下一步：
1. 提交并推送规划基线
2. 创建 Phase 7 worktree 和分支
3. 按 IMPLEMENTATION_PLAN 执行 M1-M4

上下文预算规则：
默认只加载本 handoff、Phase 7 包和当前任务代码；只有 owner 或阶段边界冲突时才扩展到长期文档。
