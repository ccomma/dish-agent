# Phase 6 Evidence Commands

本文件用于记录 Phase 6 评测、回归与性能采样时的真实命令和环境前提。

## 使用规则

- 每次采样至少记录：命令、日期、分支 / commit、环境前提、输出摘要
- 若命令依赖外部组件（如 ES、Milvus、Redis、Testcontainers），需显式写出启用条件
- `ACCEPTANCE.md` 只引用本文件中的结论，不重复维护完整命令历史

## 记录模板

| date | branch_or_commit | command | environment | notes |
|------|------------------|---------|-------------|-------|
| TBD | TBD | `mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false` | local baseline | 待真实执行后补充 |
