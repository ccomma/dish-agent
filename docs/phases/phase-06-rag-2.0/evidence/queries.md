# Phase 6 Query Set

本文件用于记录 Phase 6 的固定 query-set 与人工标注说明。

## 使用规则

- 每条 query 至少记录：`query`、`category`、`expected_docs`、`notes`
- `category` 默认覆盖：`exact_search`、`fuzzy_reasoning`、`multi_hop`、`policy`、`faq`
- `expected_docs` 使用稳定文档标识，不用临时自然语言描述替代
- 若某条 query 只在 ES provider 启用后才成立，需显式标注 `requires_es=true`

## 固定 smoke query-set（v1）

| query | category | expected_docs | notes |
|------|----------|---------------|-------|
| 宫保鸡丁 花生 | exact_search | dish-gongbao.md | 菜单 / 食材精确匹配；由 `Phase6RetrievalEvaluationTest` 执行 |
| 麻婆豆腐 豆腐 | exact_search | dish-mapo.md | 菜单 / 食材精确匹配；由 `Phase6RetrievalEvaluationTest` 执行 |
| 退款 上桌 | policy | policy-refund.md | 政策条款匹配；由 `Phase6RetrievalEvaluationTest` 执行 |

该样本集是 in-memory provider 的最小可复现 smoke 集，不代表生产门店全量评测集；ES provider 与外部 Milvus 启用后必须使用同一 query-set 扩展采样。
