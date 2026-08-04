# Phase 9 技术设计：多模态资产与知识图谱

`dish-control-api` 定义 `KnowledgeGraphService`；`dish-memory` 拥有图谱真相、校验、遍历和 provider 防腐端口。Gateway/Agent 不直接访问 Neo4j。图谱召回通过 `GraphKnowledgeRetrievalPort` 进入 Phase 6 candidate pipeline。

```text
node/edge/asset -> KnowledgeGraphService -> GraphStorePort -> InMemory / Neo4j HTTP
query -> bounded traversal -> evidence paths -> graph candidates -> Phase 6 rerank
```

合同包括 `KnowledgeNode`、`KnowledgeEdge`、`KnowledgeAsset`、upsert/delete result 和 `GraphPathQuery/Result`。所有写入与删除均要求合法 `traceId`。显式路径查询必须提供 `startNodeId`；检索通道只通过受限节点名称词法匹配解析起点，不调用 LLM、不开放任意 Cypher。nodeType/relation 使用受限 token；attributes 只允许小型字符串 map。asset 仅允许 `https`/`s3` URI，MIME 允许 jpeg/png/webp，altText 最大 500，checksum 必填。遍历最大 3 hop、limit 最大 50、visited 防环。

`GraphStorePort` 是唯一存储 seam。Neo4j 使用 `/db/{database}/tx/commit` 参数化 Cypher，tenantId 出现在所有 MATCH/MERGE 条件中；配置 base-url、database、认证、timeout。provider 失败返回 unavailable，检索编排跳过 graph channel。

默认 `memory.knowledge-graph.provider=inmemory`；本阶段不自动从聊天推断图事实。alt text 可用于构建检索文档，但 URI 不进入 embedding。真实 Neo4j 约束、索引、TLS、权限和性能属于部署验收。
