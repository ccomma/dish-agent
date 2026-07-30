# Phase 6 Final Metrics

本文件用于记录 Phase 6 收尾时的最终指标结果。

## 使用规则

- 必须与 `metrics-baseline.md` 使用同一批或可对齐的 query-set 口径
- 若 ES provider 未启用，需显式区分：
  - 已验证能力
  - 未启用能力
  - 降级验证结果
- 若某项能力以条件完成或阶段性降级收尾，需在 `notes` 中说明原因

## 2026-07-30 最终采样

| metric | value | provider_mode | notes |
|--------|-------|---------------|-------|
| Recall@5 | 1.00 | in-memory hybrid（vector + canonical BM25 + RRF） | `Phase6RetrievalEvaluationTest` 在 query-set v1 的 3 条样本上执行；仅代表该 smoke 集。 |
| MRR | 1.00 | in-memory hybrid（vector + canonical BM25 + RRF） | 同上。 |
| NDCG@5 | 1.00 | in-memory hybrid（vector + canonical BM25 + RRF） | 同上。 |
| 检索 P95 | 1.528 ms | in-memory hybrid（100 次，3 条 query 循环） | 合并提交 `8719696` 在 `main` 复验时的 `Phase6RetrievalLatencyTest` 本机结果；不包含网络、Milvus、ES 或 cross-encoder 延迟。 |
| cache correctness | TTL、租户隔离、写入失效通过 | in-process result cache | `RetrievalResultCacheTest` 与 `MemoryRetrievalEngineChannelTest` 覆盖。 |

### Provider 决策门

- 已验证：向量通道、canonical in-memory BM25 通道、并行编排与 500ms 单通道超时、RRF、单路故障降级、精排失败回退、动态 TopK、领域 metadata 过滤、TTL 缓存与固定 query-set 评测。
- 已通过隔离契约测试：ES executable template、strict `text + dense_vector` mapping、三种 bootstrap mode、read / write alias、bulk upsert / 部分失败、单次 top-level `match + knn`、一致的 tenant / GLOBAL / layer / metadata pre-filter、响应映射与 relevance 归一化；没有使用 ES 原生 RRF。
- 未启用真实环境：Elasticsearch 集群、外部 Milvus 分区 / 索引参数调优、生产级 cross-encoder。当前 ES 结论只覆盖 adapter contract，不覆盖版本兼容性、网络延迟、真实 analyzer、召回质量或生产参数。
