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

当前状态：
Phase 6 `RAG 2.0 — 多路召回与智能检索` 已完成实现、验收并合并到 `main`。ADR-007 provider 防腐、Elasticsearch `match + knn` 与 M2c 生产索引合同均已落地；真实 ES 集群验证保留为部署环境项。下一项正式工作是在独立 phase package 中规划 Phase 7，尚未进入实现。

阶段目标：
在不改变现有 `MemoryReadService` 对外契约的前提下，把检索基础设施升级为多路召回、级联重排、动态 TopK 与领域化 chunk 策略，并为后续 Agentic RAG 预留可复用底座。

分支与提交策略：
- Phase 6 实现分支：`phase-06-rag-2.0`，关键提交 `2b3c294`
- `main` 合并提交：`8719696`（`merge: 完成阶段 6`）
- Phase 分支与 `.worktrees/phase-06-rag-2.0` 暂时保留，作为阶段证据；不强推

已完成范围：
- `dish-memory` 并行多通道检索、500ms 单通道超时隔离、RRF、级联排序、动态 TopK、领域分块 / metadata 过滤、TTL 缓存和固定 query-set 评测
- `dish-agent-dish` 从本地检索 / 本地知识预热迁移为按业务 query 消费 `MemoryReadResult`；Gateway memory 仅作控制面 preview，reflection 扩写后按新 query 重检索
- Phase 6 evidence、验收和 provider 决策门已回写
- 已接受 ADR-007：ES 使用单次 `match + knn`，不依赖原生 RRF；Milvus / InMemory 双路继续应用层 RRF
- `KnowledgeIndexPort` / `HybridKnowledgeRetrievalPort` 已接入写入与读取主链；ES / portable 两个 adapter 可由配置互斥选择
- 最新 `dish-memory` 66 项、`dish-agent-dish` 5 项跨模块回归通过；主微服务链 10 个 reactor 模块编译通过
- M2c 已实现：版本化物理索引、可执行 composable template、read / write alias、strict mapping、三种 bootstrap mode、schema / embedding fail-fast、bulk 部分失败识别和有界重试；完整合同位于 `docs/technical/elasticsearch-long-term-index-contract.md`

非范围：
- 将 Agentic RAG 提前并入 Phase 6 执行范围
- 把 in-memory smoke 结果描述为 ES、Milvus 或生产指标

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
1. 若启动 Phase 7，先按 `PRD -> 技术设计 -> 测试计划 -> 实现计划 -> HANDOFF` 建立新的 phase package，再创建实现分支
2. 若提供真实 ES 环境，执行集群兼容性、权限、TLS、alias 切换与 query-set 参数调优；不得把当前无集群契约测试写成生产实测

上下文预算规则：
默认只加载 handoff、开发流程和当前 phase 文档。除非出现命名冲突、阶段边界不清或历史决策矛盾，否则不要一次性读取全部技术设计与 ADR。
