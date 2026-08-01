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
Phase 7 `智能对话引擎` 已完成实现、验收并合并到 `main`。下一阶段为 Phase 8 `记忆系统升级`，尚未建立执行包，正式实施前必须先完成 planning layers。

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
- Phase 7 实现提交为 `4d07f1d`，上下文解析、澄清短路、轮次持久化和 conversation metrics 已落地
- Phase 7 验收提交为 `795b61a`，合并提交为 `3deda34`
- 阶段回归结果：Gateway 47、dish-memory 67、dish-agent-dish 5 个测试全部通过；10 模块主线编译通过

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
1. Phase 8 开始前运行 `product-plan`，建立 PRD、技术设计、测试计划、HANDOFF、IMPLEMENTATION_PLAN 与 ACCEPTANCE
2. 明确跨 session 用户画像、偏好、summary 的生命周期、隐私和清理边界
3. 未完成 Phase 8 planning 前，不直接进入代码实现

上下文预算规则：
默认只加载本 handoff、Phase 7 包和当前任务代码；只有 owner 或阶段边界冲突时才扩展到长期文档。
