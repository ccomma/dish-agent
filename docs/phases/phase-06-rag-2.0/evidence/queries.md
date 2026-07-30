# Phase 6 Query Set

本文件用于记录 Phase 6 的固定 query-set 与人工标注说明。

## 使用规则

- 每条 query 至少记录：`query`、`category`、`expected_docs`、`notes`
- `category` 默认覆盖：`exact_search`、`fuzzy_reasoning`、`multi_hop`、`policy`、`faq`
- `expected_docs` 使用稳定文档标识，不用临时自然语言描述替代
- 若某条 query 只在 ES provider 启用后才成立，需显式标注 `requires_es=true`

## 记录模板

| query | category | expected_docs | notes |
|------|----------|---------------|-------|
| 示例：宫保鸡丁怎么做 | exact_search | dish-gongbao | 基础精确检索样本 |
