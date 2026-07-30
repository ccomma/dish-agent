# Phase 6 Final Metrics

本文件用于记录 Phase 6 收尾时的最终指标结果。

## 使用规则

- 必须与 `metrics-baseline.md` 使用同一批或可对齐的 query-set 口径
- 若 ES provider 未启用，需显式区分：
  - 已验证能力
  - 未启用能力
  - 降级验证结果
- 若某项能力以条件完成或阶段性降级收尾，需在 `notes` 中说明原因

## 记录模板

| metric | value | provider_mode | notes |
|--------|-------|---------------|-------|
| Recall@5 | TBD | vector_only / hybrid | 收尾时补充真实结果 |
