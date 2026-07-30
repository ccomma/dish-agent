# Phase 6 交接文档

加载顺序：
1. `docs/process/DEVELOPMENT_FLOW.md`
2. `docs/prd/phase-06-rag-2.0.md`
3. `docs/technical/phase-06-rag-technical-design.md`
4. `docs/testing/phase-06-rag-2.0-test-plan.md`
5. `docs/phases/phase-06-rag-2.0/IMPLEMENTATION_PLAN.md`
6. ES 生产实施计划：
   `docs/phases/phase-06-rag-2.0/ES_PRODUCTION_IMPLEMENTATION_PLAN.md`

当前阶段：
Phase 6 `RAG 2.0 — 多路召回与智能检索` 已完成并合并到 `main`。本文档作为已关闭阶段的恢复与审计入口保留。

阶段目标：
把当前单路检索升级为可扩展的检索基础设施，覆盖双路召回、级联重排、动态 TopK、领域化 chunk 策略、缓存与索引优化，并保持对上游调用方的兼容。

分支与提交策略：
- Phase 分支：`phase-06-rag-2.0`，工作区为 `.worktrees/phase-06-rag-2.0`
- Phase 实现提交：`2b3c294`（已推送到 `origin/phase-06-rag-2.0`）
- `main` 合并提交：`8719696`（`merge: 完成阶段 6`）
- Phase 分支与 worktree 暂时保留作为阶段证据
- 不强推

已完成范围：
- 向量和 canonical in-memory BM25 并行双路召回、500ms 单通道超时隔离、RRF、单路故障降级、粗排 / 可替换精排 / 动态 TopK
- 菜单、菜谱、政策、FAQ 分块与 metadata 富化，编排层 metadata 过滤
- 查询结果 TTL 缓存及写入失效
- `dish-agent-dish` 业务 RAG 按当前 query 消费统一 `MemoryReadResult`，不再保留本地向量库或本地长期知识预热；Gateway memory 仅作控制面 preview，reflection 扩写后重检索
- 固定 query-set、质量指标与 in-memory P95 证据
- ADR-007 已固定并实现两个深 provider seam；portable adapter 使用应用层 RRF，ES adapter 使用单次 `match + knn`
- M2c 已完成：可执行 composable template、版本化物理索引、read / write alias、strict mapping、三种 bootstrap mode、schema / embedding fail-fast 与无停机 schema 迁移合同已落地
- ES 查询只走 read alias，幂等 bulk 只走 write alias；HTTP 和 item 级 429 / 502 / 503 有界重试，永久错误与最终部分失败显式抛出；真实 ES 集群未在本地启用
- provider 最终 relevance 直接进入主引擎，不再被当作 vector score 二次加权；外部 dense provider 默认禁止静默回退到实例内存 truth

非范围：
- Agentic RAG 三层自主检索
- GraphRAG
- 多模态检索
- 跨 Agent 的策略共享

关键文档：
- PRD：`docs/prd/phase-06-rag-2.0.md`
- 技术设计：`docs/technical/phase-06-rag-technical-design.md`
- 测试计划：`docs/testing/phase-06-rag-2.0-test-plan.md`
- 实现计划：`docs/phases/phase-06-rag-2.0/IMPLEMENTATION_PLAN.md`
- 验收记录：`docs/phases/phase-06-rag-2.0/ACCEPTANCE.md`
- 相关 ADR：`docs/adr/ADR-003-multi-recall-fusion.md`

文件归属与避免项：
- 本 handoff 只维护 Phase 6 的操作边界，不重复设计论证
- `docs/discovery/PRODUCT_BRIEF.md` 与 `docs/discovery/AGENTIC_RAG_DESIGN.md` 是未来方向输入，不能替代当前 phase 文档
- `docs/discovery/INTERVIEW_SHOWCASE_PRODUCT_BRIEF.md` 只影响 `docs/interview/` 与表达优先级，不直接决定当前 phase 的 owner / contract / acceptance truth

验证命令：
```bash
mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn test -pl dish-agent-dish,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
```

下一步：
1. 新需求不得继续扩写已关闭的 Phase 6；Phase 7 应先建立独立 planning package 和实现分支
2. 若提供真实 ES 环境，执行集群兼容性、索引生命周期与 query-set 参数调优

上下文预算规则：
实现过程中优先读取 PRD、技术设计、测试计划和实现计划；只有在后续阶段边界发生变化时，才回看 roadmap 和 discovery 文档。
