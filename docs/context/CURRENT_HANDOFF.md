# CURRENT_HANDOFF.md

加载顺序：
1. `docs/phases/phase-06-rag-2.0/HANDOFF.md`
2. 当前阶段配套文档：
   `docs/prd/phase-06-rag-2.0.md`
   `docs/technical/phase-06-rag-technical-design.md`
   `docs/testing/phase-06-rag-2.0-test-plan.md`
3. 在进入正式实现、阶段切换或中途重规划前，读取：
   `docs/process/DEVELOPMENT_FLOW.md`
4. 恢复执行时遵循 phase flow：
   `创建 / 切换 phase 分支 -> 实现 -> 最小验证 -> 验收 -> 合并`
5. 需要 `docs/` 目录 ownership 或辅助层规则时，读取：
   `docs/README.md`
6. 只有在需要长期判断或后续阶段信息时，才继续读取 `DESIGN.md` 与 roadmap

当前阶段：
Phase 6 `RAG 2.0 — 多路召回与智能检索` 的主规划已完成对齐，但进入正式实现前仍需先完成 `M0`：收敛 canonical owner、知识 ingestion cutover、单请求单检索真相与评测证据路径。

阶段目标：
在不改变现有 `MemoryReadService` 对外契约的前提下，把检索基础设施升级为多路召回、级联重排、动态 TopK 与领域化 chunk 策略，并为后续 Agentic RAG 预留可复用底座。

分支与提交策略：
- 仓库当前位于 `main`
- 当前工作区已收敛到可继续规划修补的稳定状态；开始 Phase 6 实现前仍需再次确认 `git status --short`
- 开始 Phase 6 实现前，应先从当前稳定状态创建 `phase-06-rag-2.0` 分支，再按 `M0` 收敛 owner / ingestion / evidence-path 决策
- 未明确要求前，不自动提交、不强推

当前范围：
- 收敛当前规范化后的项目文档层级和 Phase 6 文档包
- 在进入实现前把 Phase 6 的 PRD、技术设计、测试计划、实现计划、handoff、acceptance 对 owner / ingestion / retrieval / evidence-path 的说法统一为单一真相
- 保持 Phase 6 与后续 Agentic RAG 的边界清晰

非范围：
- 直接开始 Phase 6 代码实现
- 将 Agentic RAG 提前并入 Phase 6 执行范围
- 重写已完成 phase 的历史事实或 acceptance 证据

关键文档：
- `README.md`
- `DESIGN.md`
- `docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md`
- `docs/process/DEVELOPMENT_FLOW.md`
- `docs/phases/phase-06-rag-2.0/HANDOFF.md`
- `docs/prd/phase-06-rag-2.0.md`
- `docs/technical/phase-06-rag-technical-design.md`
- `docs/testing/phase-06-rag-2.0-test-plan.md`
- `docs/phases/phase-06-rag-2.0/IMPLEMENTATION_PLAN.md`
- `docs/phases/phase-06-rag-2.0/ACCEPTANCE.md`

文件归属与避免项：
- 本 handoff 只拥有“当前执行态摘要”，不复制 PRD、技术设计、roadmap 的长内容
- `docs/discovery/` 是上游输入目录，不要把它当作当前执行态的正式真相层
- `docs/discovery/PRODUCT_BRIEF.md` 与 `docs/discovery/AGENTIC_RAG_DESIGN.md` 只在未来方向需要回溯时按需读取，不属于当前默认主链
- `docs/discovery/INTERVIEW_SHOWCASE_PRODUCT_BRIEF.md` 当前仅作为表达层与面试材料输入，不直接改写当前 Phase 6 execution truth
- 若需补充模块分层约束，写回 `AGENTS.md`，不要继续堆到 handoff

验证命令：
```bash
git status --short
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false
```

下一步：
1. 从当前稳定状态创建 `phase-06-rag-2.0` 分支
2. 按 `IMPLEMENTATION_PLAN.md` 从 `M0` 开始执行：先固化 canonical owner、知识 ingestion cutover、单请求单检索真相、评测口径与 ES decision gate
3. 通过适配层让 `dish-agent-dish` 直接消费 `MemoryReadResult`，并停止把本地知识预热链当成长期并行主链
4. 再进入 `M1` 及后续实现里程碑
5. 在实现过程中把真实验证证据持续回写 `ACCEPTANCE.md`

上下文预算规则：
默认只加载 handoff、开发流程和当前 phase 文档。除非出现命名冲突、阶段边界不清或历史决策矛盾，否则不要一次性读取全部技术设计与 ADR。
