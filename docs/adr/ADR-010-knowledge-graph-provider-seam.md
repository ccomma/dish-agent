# ADR-010：知识图谱采用 provider 防腐端口

## 状态

Accepted — 2026-08-01

## 决策

图谱真相归 `dish-memory`；业务层只依赖 `KnowledgeGraphService`，存储经 `GraphStorePort` 切换 in-memory/Neo4j。所有节点、关系、路径强制 tenant 条件。图文能力先登记外部对象 URI 与 alt text，不引入二进制存储或视觉推断。

## 结果

图数据库产品不会泄漏到 Gateway/Agent；本地可确定性测试，生产提供 Neo4j 地址即可接入。代价是本阶段不宣称具备 OCR/视觉理解。
