# Phase 6 Evidence Commands

本文件用于记录 Phase 6 评测、回归与性能采样时的真实命令和环境前提。

## 使用规则

- 每次采样至少记录：命令、日期、分支 / commit、环境前提、输出摘要
- 若命令依赖外部组件（如 ES、Milvus、Redis、Testcontainers），需显式写出启用条件
- `ACCEPTANCE.md` 只引用本文件中的结论，不重复维护完整命令历史

## 记录模板

| date | branch_or_commit | command | environment | notes |
|------|------------------|---------|-------------|-------|
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区） | `mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false` | 本地 JDK 17；in-memory vector + canonical BM25；未启用 ES / Milvus 外部 provider | 46 项测试通过，0 failures / 0 errors；覆盖 M1-M5 的 memory 回归。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区） | `mvn test -pl dish-memory -am -s settings-test.xml -Dtest=Phase6RetrievalLatencyTest -Dsurefire.failIfNoSpecifiedTests=false -DfailIfNoTests=false` | 同上；100 次固定 query 循环 | 1 项测试通过；初始 P95 为 0.459 ms，随后一次跨模块回归为 0.469 ms；最终口径以后续完整回归记录为准。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区） | `mvn test -pl dish-agent-dish,dish-memory -am -s settings-test.xml -DfailIfNoTests=false` | 本地 JDK 17；未启用 ES / Milvus 外部 provider | 契约修复后 `dish-agent-dish` 5 项、`dish-memory` 48 项测试通过，0 failures / 0 errors；覆盖 Gateway preview 隔离、ReAct reflection 扩写重检索与慢通道超时，固定 P95 采样为 0.612 ms。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区） | `mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml` | 本地 JDK 17 | 主微服务链 10 个 reactor 项全部编译通过。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区） | `mvn test -s settings-test.xml` | 本地 JDK 17 | Phase 6 涉及模块均通过；`langchain4j-enterprise` 22 项既有测试失败，原因是仓库未提供该模块强制加载的 `config.properties`，与本阶段改动无关。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区，ADR-007 实施后） | `mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false` | 本地 JDK 17；portable in-memory 运行测试；ES 使用 fake transport 做无集群契约测试 | `dish-memory` 52 项测试通过，0 failures / 0 errors；包含 provider seam、ES mapping / match+knn / filter / response contract 与 relevance 不二次加权。该次固定样本 P95 为 0.363 ms。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区，ADR-007 实施后） | `mvn test -pl dish-agent-dish,dish-memory -am -s settings-test.xml -DfailIfNoTests=false` | 本地 JDK 17；portable in-memory 运行测试；未启用真实 ES / Milvus | `dish-agent-dish` 5 项、`dish-memory` 52 项测试通过，0 failures / 0 errors；最终固定样本 P95 为 0.471 ms。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区，ADR-007 实施后） | `mvn test -pl dish-agent-dish -am -s settings-test.xml -DfailIfNoTests=false` | 本地 JDK 17；未启用真实 ES / Milvus | `dish-agent-dish` 5 项测试通过，0 failures / 0 errors；业务 RAG 统一 memory 入口回归通过。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区，ADR-007 实施后） | `mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml` | 本地 JDK 17 | 主微服务链 10 个 reactor 项全部编译通过。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区，M2c 实施后） | `mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false` | 本地 JDK 17；portable in-memory 运行测试；ES 使用 fake transport 与 executable JSON 做无集群契约测试 | `dish-memory` 65 项测试通过，0 failures / 0 errors；覆盖 template 一致性、三种 bootstrap mode、schema / embedding fail-fast、read / write alias、bulk 部分失败与 item retry 分类。该次固定样本 P95 为 0.652 ms。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区，M2c 最终验证） | `mvn test -pl dish-agent-dish,dish-memory -am -s settings-test.xml -DfailIfNoTests=false` | 本地 JDK 17；未启用真实 ES / Milvus | `dish-agent-dish` 5 项、`dish-memory` 66 项测试通过，0 failures / 0 errors；该次固定样本 P95 为 3.158 ms。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区，M2c 最终验证） | `mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml` | 本地 JDK 17 | 主微服务链 10 个 reactor 项全部编译通过。 |
| 2026-07-30 | `phase-06-rag-2.0`（未提交工作区，M2c 最终验证） | `mvn test -s settings-test.xml` | 本地 JDK 17；仓库未提供 `langchain4j-enterprise/config.properties` | Phase 6 及其他前置 reactor 通过；仅 `langchain4j-enterprise` 仍为既有的 22 errors，均由缺少 `config.properties` 引起。 |
| 2026-07-30 | `main`，合并提交 `8719696` | `mvn test -pl dish-agent-dish,dish-memory -am -s settings-test.xml -DfailIfNoTests=false` | 本地 JDK 17；未启用真实 ES / Milvus | 合并后复验通过：`dish-agent-dish` 5 项、`dish-memory` 66 项测试均为 0 failures / 0 errors；固定样本 P95 为 1.528 ms。 |
| 2026-07-30 | `main`，合并提交 `8719696` | `mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml` | 本地 JDK 17 | 合并后复验通过，主微服务链 10 个 reactor 项全部编译成功。 |
