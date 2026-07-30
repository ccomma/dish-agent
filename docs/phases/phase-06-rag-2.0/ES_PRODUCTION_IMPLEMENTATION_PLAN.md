# Elasticsearch 生产索引合同 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让 `dish-memory` 在获得 Elasticsearch 8.11+ 集群地址后，可按版本化模板和读写别名直接完成启动校验、批量写入及 `match + knn` 混合检索。

**Architecture:** 保持 `KnowledgeIndexPort` / `HybridKnowledgeRetrievalPort` 为领域防腐边界，在 ES adapter 内进一步拆分索引合同、启动校验和 HTTP transport。运行时只感知 read / write alias；物理索引和 template 只由 bootstrap 组件管理，生产默认只校验不修改集群元数据。

**Tech Stack:** Java 17、Spring Boot `RestClient`、Jackson、Elasticsearch 8.11+ typeless REST、JUnit 5、Maven。

---

### Task 1: 固化可执行 template 与 Java 索引合同

**Files:**
- Create: `dish-memory/src/main/resources/elasticsearch/dish-memory-long-term-template-v1.json`
- Create: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchIndexContract.java`
- Create: `dish-memory/src/test/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchIndexContractTest.java`

- [x] **Step 1: Write the failing test**

  测试加载 classpath JSON，并断言 `dynamic=strict`、全部 15 个顶层字段、`dense_vector.dims=128`、HNSW 参数、template pattern 和 `_meta` 与 `ElasticsearchIndexContract` 一致。

- [x] **Step 2: Run test to verify it fails**

  Run: `mvn test -pl dish-memory -am -s settings-test.xml -Dtest=ElasticsearchIndexContractTest -DfailIfNoTests=false`
  Expected: FAIL，因为合同类和 template 资产尚不存在。

- [x] **Step 3: Write minimal implementation**

  `ElasticsearchIndexContract` 统一生成 template、首个物理索引 alias body 和预期 mapping；JSON 资产提供默认 schema v1 可直接通过 `PUT /_index_template/dish-memory-long-term-template-v1` 执行。

- [x] **Step 4: Run test to verify it passes**

  Run: `mvn test -pl dish-memory -am -s settings-test.xml -Dtest=ElasticsearchIndexContractTest -DfailIfNoTests=false`
  Expected: PASS。

### Task 2: 实现 bootstrap modes 与 fail-fast 校验

**Files:**
- Create: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchBootstrapMode.java`
- Create: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchIndexBootstrap.java`
- Modify: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchTransport.java`
- Modify: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/RestElasticsearchTransport.java`
- Create: `dish-memory/src/test/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchIndexBootstrapTest.java`

- [x] **Step 1: Write the failing tests**

  覆盖：`disabled` 不访问集群；`validate` 缺 alias 失败；`create-or-validate` 安装 template 并创建带 read / write alias 的物理索引；mapping 的 schema version、embedding model、维度或 write target 不一致时失败。

- [x] **Step 2: Run tests to verify they fail**

  Run: `mvn test -pl dish-memory -am -s settings-test.xml -Dtest=ElasticsearchIndexBootstrapTest -DfailIfNoTests=false`
  Expected: FAIL，因为 bootstrap 类型和 transport 管理操作尚不存在。

- [x] **Step 3: Write minimal implementation**

  扩展 transport 的 template/index existence、PUT template、create index、mapping 和 alias 查询；bootstrap 在 `create-or-validate` 先补齐资源，再与 `ElasticsearchIndexContract` 做严格校验。非法 mode、`k > numCandidates` 和 schema 不匹配抛出明确异常。

- [x] **Step 4: Run tests to verify they pass**

  Run: `mvn test -pl dish-memory -am -s settings-test.xml -Dtest=ElasticsearchIndexBootstrapTest -DfailIfNoTests=false`
  Expected: PASS。

### Task 3: 改为 read alias 查询和 write alias bulk upsert

**Files:**
- Modify: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchHybridKnowledgeAdapter.java`
- Create: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchBulkOperation.java`
- Create: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchBulkWriteException.java`
- Modify: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/RestElasticsearchTransport.java`
- Modify: `dish-memory/src/test/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchHybridKnowledgeAdapterTest.java`
- Create: `dish-memory/src/test/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchBulkResponseTest.java`

- [x] **Step 1: Write the failing tests**

  断言 `_search` 目标是 read alias、整批稳定 `_id` 写入 write alias、source 包含顶层 `documentType/schemaVersion/embeddingModel/embeddingDimension`，以及 HTTP 200 中任一 bulk item 失败都会抛出包含 `_id/status/reason` 的异常。

- [x] **Step 2: Run tests to verify they fail**

  Run: `mvn test -pl dish-memory -am -s settings-test.xml -Dtest=ElasticsearchHybridKnowledgeAdapterTest,ElasticsearchBulkResponseTest -DfailIfNoTests=false`
  Expected: FAIL，因为 adapter 仍使用物理 index 逐条 PUT。

- [x] **Step 3: Write minimal implementation**

  adapter 移除运行时建索引行为，构造 bulk operations 后一次写 write alias；transport 使用 NDJSON `_bulk` 并逐项解析错误；查询固定发往 read alias。不可重试的 mapping/auth 错误立即失败，幂等 bulk 的 429/502/503 使用有界三次退避。

- [x] **Step 4: Run tests to verify they pass**

  Run: `mvn test -pl dish-memory -am -s settings-test.xml -Dtest=ElasticsearchHybridKnowledgeAdapterTest,ElasticsearchBulkResponseTest -DfailIfNoTests=false`
  Expected: PASS。

### Task 4: 接线生产配置并同步验收证据

**Files:**
- Modify: `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchKnowledgeConfiguration.java`
- Modify: `dish-memory/src/main/resources/application.yml`
- Modify: `docs/phases/phase-06-rag-2.0/ACCEPTANCE.md`
- Modify: `docs/phases/phase-06-rag-2.0/HANDOFF.md`
- Modify: `docs/context/CURRENT_HANDOFF.md`
- Modify: `docs/phases/phase-06-rag-2.0/evidence/commands.md`

- [x] **Step 1: Add configuration contract tests**

  验证默认 read / write alias、physical index、template name、schema version、bootstrap mode 和检索参数通过 Spring 装配进入 bootstrap 与 adapter。

- [x] **Step 2: Implement configuration wiring**

  注册 `ElasticsearchIndexContract`、带 `initMethod=initialize` 的 bootstrap bean，并增加 `connect-timeout/read-timeout/ca-certificate`、别名、物理索引和 schema 配置；API key 仍优先于 basic auth。

- [x] **Step 3: Run Phase 6 verification**

  Run: `mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false`
  Expected: Phase 6 memory tests PASS。

  Run: `mvn test -pl dish-agent-dish,dish-memory -am -s settings-test.xml -DfailIfNoTests=false`
  Expected: Phase 6 agent and memory tests PASS。

  Run: `mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml`
  Expected: reactor compile PASS。

- [x] **Step 4: Update acceptance and handoff**

  仅在上述契约测试通过后勾选四项 M2c；明确“无真实 ES 集群，未验证集群兼容性、TLS、权限、质量与性能”。

- [x] **Step 5: Review, commit and push**

  Run: `git diff --check && git status --short && git diff --stat`
  Expected: 无空白错误，变更仅属于 Phase 6。

  Run: `git add <Phase 6 files> && git commit -m "feat: 完成阶段 6 生产级混合检索" && git push -u origin phase-06-rag-2.0`
  Expected: commit 和远端分支创建成功；禁止 force push。

## Self-review

- Spec coverage：四项 M2c 分别由 Task 1（template/schema）、Task 2（bootstrap）、Task 3（alias/bulk）、Task 4（配置/验收）覆盖。
- Placeholder scan：计划没有未决实现占位；真实集群验证明确属于部署环境后续验收，不伪装成本地完成项。
- Type consistency：统一使用 `readAlias`、`writeAlias`、`physicalIndex`、`templateName`、`schemaVersion`、`embeddingModel`、`embeddingDimension`。
