# Phase 6 验收记录

> 2026-07-30 最终验收：ADR-007 与 M2c 已完成。无真实 ES 集群时只认定 template / adapter / bootstrap 契约通过；集群兼容性、权限、TLS、质量与性能仍属于部署环境验收。

## 退出标准清单

- [x] `MemoryReadService` 对外契约保持兼容
- [x] 双路召回可并行工作，并具备单路异常 / 超时降级
- [x] 级联重排与动态 TopK 接入主链路
- [x] 领域化 chunk 与元数据过滤链路可用
- [x] 业务主链不再保留独立主检索链与独立知识预热主链
- [x] 每次业务 query 只消费对应的 canonical retrieval result；Gateway preview 不进入回答上下文，reflection 扩写后按新 query 重检索
- [x] Phase 6 定义的关键测试与性能采样完成
- [x] 当前阶段产物与风险已记录完毕
- [x] ES 与 portable 两个 adapter 落在深 provider seam 后
- [x] ES 请求契约包含 `match + knn` 与一致的租户 / layer pre-filter
- [x] 长期知识最终 relevance 不发生二次 keyword/vector 加权
- [x] 版本化物理索引、composable template 与 read / write alias 资产可直接执行
- [x] Java 写入字段与 strict mapping 一致，并补齐顶层 `documentType` 和 schema / embedding 标识
- [x] `validate` / `create-or-validate` / `disabled` 三种 bootstrap mode 与 schema mismatch fail-fast 通过测试
- [x] ES 查询只走 read alias，bulk upsert 只走 write alias 并识别部分失败

## 证据路径

本 phase 的真实证据统一归档为：

- `docs/phases/phase-06-rag-2.0/evidence/queries.md`
- `docs/phases/phase-06-rag-2.0/evidence/metrics-baseline.md`
- `docs/phases/phase-06-rag-2.0/evidence/metrics-final.md`
- `docs/phases/phase-06-rag-2.0/evidence/commands.md`

本文件只记录结论、状态与风险，不替代明细证据资产。

## 实际运行命令

已执行的最终回归：

```bash
mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn test -pl dish-agent-dish,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
```

实际运行命令与环境前提需同步写入 `docs/phases/phase-06-rag-2.0/evidence/commands.md`。

## 实际结果

截至 2026-07-30，Phase 6 实现与本地验收完成：

- `dish-memory` 通过 `KnowledgeIndexPort` / `HybridKnowledgeRetrievalPort` 隔离检索产品；portable adapter 以 `RetrievalChannel` 并行执行 dense 和 canonical in-memory BM25 双路，默认 500ms 单通道超时，应用层 RRF 后进入重排与动态 TopK。
- Elasticsearch adapter 对 canonical chunk 建立 `text + dense_vector` 索引，在一次 `_search` 中发送 `match + knn`，两侧共享 tenant、GLOBAL、layer 与 metadata pre-filter；不依赖 ES 原生 RRF。
- 长期知识写入在统一 ingestion path 中完成菜单、菜谱、政策和 FAQ 分块与 metadata 富化；检索编排支持 metadata 过滤。
- `dish-agent-dish` 删除本地 `EmbeddingStore`、检索器和知识预热器，改为按当前业务 query 消费 `MemoryReadResult`；Gateway snippets 仅是控制面 preview，不进入回答上下文，reflection 扩写后会以新 query 再次读取长期知识。
- TTL 查询结果缓存覆盖命中、过期、租户隔离和写入失效。
- 最新回归中，`dish-memory` 66 项测试通过，0 failures / 0 errors；跨 `dish-agent-dish` 回归与主微服务链编译结果见 evidence 文件。
- query-set v1（3 条）在 in-memory hybrid 模式下得到 Recall@5、MRR、NDCG@5 均为 1.00；合并后的 `main` 上，100 次固定样本循环的最终复验 P95 为 1.528 ms。完整口径见 evidence 文件。
- ES adapter 已实现版本化 template、read / write alias、三种 bootstrap mode、strict schema / embedding fail-fast、bulk 幂等写入与部分失败识别、单请求混合查询、响应映射和有界 TLS 连接配置；本地没有真实 ES 集群，因此这里只认定 contract 已验证，不认定集群兼容性、质量或性能已验证。
- 全量 `mvn test -s settings-test.xml` 已执行；Phase 6 涉及模块通过，但无关的 `langchain4j-enterprise` 有 22 项既有测试因缺少未纳入仓库的 `config.properties` 失败。该环境前置问题未在本阶段修改，详见 `evidence/commands.md`。

## 最终制品

- `docs/prd/phase-06-rag-2.0.md`
- `docs/technical/phase-06-rag-technical-design.md`
- `docs/testing/phase-06-rag-2.0-test-plan.md`
- `docs/phases/phase-06-rag-2.0/IMPLEMENTATION_PLAN.md`
- `docs/phases/phase-06-rag-2.0/ES_PRODUCTION_IMPLEMENTATION_PLAN.md`
- `docs/technical/elasticsearch-long-term-index-contract.md`
- `docs/adr/ADR-003-multi-recall-fusion.md`
- `docs/adr/ADR-007-search-provider-anti-corruption-and-elasticsearch-hybrid.md`
- `docs/phases/phase-06-rag-2.0/evidence/queries.md`
- `docs/phases/phase-06-rag-2.0/evidence/metrics-baseline.md`
- `docs/phases/phase-06-rag-2.0/evidence/metrics-final.md`
- `docs/phases/phase-06-rag-2.0/evidence/commands.md`
- 与 Phase 6 代码实现对应的最终文件清单
- `dish-memory/src/main/java/com/example/dish/memory/retrieval/RetrievalChannel.java`
- `dish-memory/src/main/java/com/example/dish/memory/retrieval/RetrievalChannelOrchestrator.java`
- `dish-memory/src/main/java/com/example/dish/memory/retrieval/VectorRetrievalChannel.java`
- `dish-memory/src/main/java/com/example/dish/memory/knowledge/KnowledgeIndexPort.java`
- `dish-memory/src/main/java/com/example/dish/memory/knowledge/HybridKnowledgeRetrievalPort.java`
- `dish-memory/src/main/java/com/example/dish/memory/knowledge/portable/PortableHybridKnowledgeAdapter.java`
- `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchHybridKnowledgeAdapter.java`
- `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchIndexContract.java`
- `dish-memory/src/main/java/com/example/dish/memory/knowledge/elasticsearch/ElasticsearchIndexBootstrap.java`
- `dish-memory/src/main/resources/elasticsearch/dish-memory-long-term-template-v1.json`
- M1 对应的 `dish-memory` 回归测试

## 提交 / 分支证据

实现、验收与合并已完成：

- Phase 分支：`phase-06-rag-2.0`
- Phase 关键提交：`2b3c294`（`feat: 完成阶段 6 生产级混合检索`）
- 远端阶段分支：`origin/phase-06-rag-2.0` 已同步到 `2b3c294`
- `main` 合并提交：`8719696`（`merge: 完成阶段 6`）
- Phase 分支与 worktree 暂时保留，作为阶段实现与验收证据

## 剩余风险

当前已知但尚未验证的风险：

- Elasticsearch adapter 已通过隔离契约测试，但真实 ES 版本兼容、鉴权、CA、最小权限、alias 切换、节点故障、真实 analyzer、boost / `k` / `num_candidates` 以及外部 Milvus 参数尚未在部署环境验证。
- `NoopFineReranker` 是稳定降级与扩展点，生产 cross-encoder 的模型选择、延迟和质量仍需独立评测。
- 当前 query-set 是 3 条 smoke 样本，不能替代真实门店、多轮和长尾问题的离线评测。
- 仓库全量测试仍需为 `langchain4j-enterprise` 提供非密钥化的测试配置或测试替身，才能获得全仓绿灯。
