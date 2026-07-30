# Elasticsearch 长期知识索引契约

## 1. 目的与适用范围

本文档定义 `dish-memory` 长期知识在 Elasticsearch 中的生产级物理结构、别名、字段、权限、初始化、校验和版本迁移契约。目标是：外部 Elasticsearch 集群准备好后，只需按本文创建模板和首个索引，再提供地址与凭据，即可切换 `memory.long-term.search-provider=elasticsearch`，不修改业务代码或 Dubbo 契约。

本文只覆盖长期知识检索，不把 Elasticsearch 用作短期记忆、审批时间线或 execution runtime 的主存储。

兼容边界：目标为官方 Elasticsearch 8.11+ 的 typeless REST API；OpenSearch 不视为等价实现，若要支持必须新增独立 adapter contract。生产集群、TLS、账号和网络由部署环境提供，本仓库不内置 Elasticsearch 容器或单节点集群作为生产依赖。

## 2. 命名与版本

| 资源 | 固定名称 / 规则 | 用途 |
|------|-----------------|------|
| composable index template | `dish-memory-long-term-template-v1` | 管理 schema v1 的 settings 与 mappings |
| physical index | `dish-memory-long-term-v001-000001` | schema v1 的首个物理索引；末段是同 schema 的 generation |
| physical index pattern | `dish-memory-long-term-v001-*` | template v1 的独占匹配范围 |
| read alias | `dish-memory-long-term-read` | 所有 `_search` 请求只访问该别名 |
| write alias | `dish-memory-long-term-write` | 所有 upsert / bulk 请求只访问该别名 |

应用不得直接读写物理索引名。索引字段或 embedding 维度发生不兼容变化时，新建 `v002-000001`、完成 replay 和增量追平后，再通过一次 `_aliases` 请求原子切换读写别名。同一 schema 的纯运维重建才递增末段 generation。

这里使用普通 index + alias，不使用 data stream：长期知识依赖稳定 `_id` 的 last-write-wins upsert，并非只追加的时序数据。

## 3. Schema v1

默认 embedding 合同：

- `schemaVersion = 1`
- `embeddingModel = hash-embedding`
- `embeddingDimension = 128`
- `embedding.similarity = cosine`
- `content` 默认使用 Elasticsearch 内置 `standard` analyzer；部署环境若提供经过验证的中文 analyzer，必须通过新索引版本切换，不能原地改变既有字段 analyzer。

字段定义：

| field | ES type | required | 说明 |
|-------|---------|----------|------|
| `entryId` | `keyword` | 是 | canonical 稳定 ID，同时作为 ES `_id` |
| `tenantId` | `keyword` | 是 | 租户边界；全局知识固定为 `GLOBAL` |
| `sessionId` | `keyword` | 是 | 来源会话或 bootstrap 会话 |
| `memoryType` | `keyword` | 是 | 记忆业务类型 |
| `memoryLayer` | `keyword` | 是 | 固定为 `LONG_TERM_KNOWLEDGE` |
| `documentType` | `keyword` | 是 | `menu` / `recipe` / `policy` / `faq` / `generic` |
| `content` | `text` | 是 | `match` 使用的 BM25 文本 |
| `embedding` | `dense_vector` | 是 | 与 embedding model 等维的向量 |
| `metadata` | `flattened` | 是 | 非高频、可扩展业务 metadata；避免动态字段爆炸 |
| `traceId` | `keyword` | 是 | 写入链路追踪标识 |
| `createdAt` | `date` | 是 | canonical chunk 创建时间 |
| `sequence` | `long` | 是 | 稳定排序辅助字段 |
| `schemaVersion` | `integer` | 是 | 当前固定为 `1` |
| `embeddingModel` | `keyword` | 是 | 生成向量的模型标识 |
| `embeddingDimension` | `integer` | 是 | 写入时实际向量维度 |

顶层 mapping 使用 `dynamic: strict`。新增高频查询字段必须先升级 schema；任意扩展信息应优先进入 `metadata`。

## 4. Composable index template

下面是 schema v1 的规范模板。仓库中的可执行 JSON 必须与此结构保持一致：

```json
{
  "index_patterns": ["dish-memory-long-term-v001-*"],
  "priority": 500,
  "version": 1,
  "_meta": {
    "owner": "dish-memory",
    "schema_version": 1,
    "embedding_model": "hash-embedding",
    "embedding_dimension": 128
  },
  "template": {
    "settings": {
      "number_of_shards": 1,
      "number_of_replicas": 1,
      "refresh_interval": "5s"
    },
    "mappings": {
      "dynamic": "strict",
      "properties": {
        "entryId": { "type": "keyword" },
        "tenantId": { "type": "keyword" },
        "sessionId": { "type": "keyword" },
        "memoryType": { "type": "keyword" },
        "memoryLayer": { "type": "keyword" },
        "documentType": { "type": "keyword" },
        "content": {
          "type": "text",
          "analyzer": "standard",
          "search_analyzer": "standard"
        },
        "embedding": {
          "type": "dense_vector",
          "dims": 128,
          "index": true,
          "similarity": "cosine",
          "index_options": {
            "type": "hnsw",
            "m": 16,
            "ef_construction": 100
          }
        },
        "metadata": { "type": "flattened", "depth_limit": 20 },
        "traceId": { "type": "keyword" },
        "createdAt": {
          "type": "date",
          "format": "strict_date_optional_time||epoch_millis"
        },
        "sequence": { "type": "long" },
        "schemaVersion": { "type": "integer" },
        "embeddingModel": { "type": "keyword" },
        "embeddingDimension": { "type": "integer" }
      }
    }
  }
}
```

模板不自动声明 read / write alias，避免创建新版本时多个索引同时成为 write target。别名只在创建物理索引或迁移时显式管理。

仓库内可直接执行的默认资产位于 `dish-memory/src/main/resources/elasticsearch/dish-memory-long-term-template-v1.json`；`ElasticsearchIndexContractTest` 会阻止该 JSON 与 Java 写入合同漂移。

## 5. 首次初始化

生产部署顺序固定为：

1. `PUT /_index_template/dish-memory-long-term-template-v1` 安装模板。
2. `POST /_index_template/_simulate_index/dish-memory-long-term-v001-000001` 检查最终 settings / mappings 和重叠模板。
3. 创建首个物理索引，并同时声明读写别名：

```json
PUT /dish-memory-long-term-v001-000001
{
  "aliases": {
    "dish-memory-long-term-read": {},
    "dish-memory-long-term-write": { "is_write_index": true }
  }
}
```

4. 校验 alias、mapping、`dense_vector.dims` 和 cluster health。
5. 配置应用使用 read / write alias，启动后执行 schema 校验。
6. 写入一条 smoke 文档并执行一次 `match + knn`，确认权限、维度和查询语法。

## 6. 应用配置合同

```yaml
memory:
  long-term:
    search-provider: elasticsearch
    embedding-provider: hash
    elasticsearch:
      base-url: https://elasticsearch:9200
      connect-timeout: 2s
      read-timeout: 3s
      ca-certificate: /etc/dish-agent/certs/elasticsearch-ca.crt
      read-alias: dish-memory-long-term-read
      write-alias: dish-memory-long-term-write
      physical-index: dish-memory-long-term-v001-000001
      template-name: dish-memory-long-term-template-v1
      schema-version: 1
      bootstrap-mode: validate
      analyzer: standard
      k: 20
      num-candidates: 100
      lexical-boost: 0.4
      vector-boost: 0.6
```

`bootstrap-mode` 只有三个合法值：

- `validate`：生产默认。应用不修改 cluster metadata，只校验 read / write alias、字段类型、schema version、embedding model 和维度；不一致则启动失败。
- `create-or-validate`：本地或演示环境。资源缺失时应用安装 template、创建 physical index 和 alias，已有资源仍执行同样校验。
- `disabled`：应用不创建也不校验，完全由外部平台负责。仅用于已有独立部署验证的环境。

如果 embedding model 或 dimension 改变，必须创建新 schema / index 版本；禁止通过修改配置让新向量写进旧索引。

生产地址应使用 HTTPS 并校验 CA。API key 优先于 basic auth；禁止提供跳过证书校验的生产配置。连接池、connect timeout 和 read timeout 必须有界，不能使用客户端无限等待默认值。

## 7. 运行时读写契约

### 写入

- `CanonicalKnowledgeIndexService` 先完成 chunk、稳定 ID 和 metadata 富化。
- ES adapter 把 `metadata.documentType` 提升为顶层 `documentType`，缺失时写 `generic`。
- 使用 write alias 和 `_bulk`，每条 action 的 `_id` 等于 `entryId`；同一 canonical chunk 重放时覆盖原文档。
- 写入不使用 `refresh=true`；默认接受 `refresh_interval=5s` 的最终可见性。
- 单批部分失败必须解析 item result 并抛出带失败 `_id` 的异常，不能把 HTTP 200 当成全批成功。
- 只对稳定 `_id` 的幂等写入重试 429 / 502 / 503，使用有上限的指数退避；mapping、dimension、认证和权限错误立即失败。

### 查询

- 所有 `_search` 只访问 read alias。
- 同一请求顶层同时包含 `query.bool.must.match(content)` 与 `knn`。
- `memoryLayer=LONG_TERM_KNOWLEDGE`、`tenantId in [current, GLOBAL]`、`documentType` 和其他 metadata 条件同时进入 lexical filter 与 kNN pre-filter。
- `k <= num_candidates <= 10000`；启动时校验配置。
- ES combined `_score` 在 adapter 内转换为 provider relevance，主检索引擎不得再次做 keyword / vector 隐式加权。
- 查询超时或 provider 错误必须作为显式通道失败暴露；不能静默切换为当前实例私有的内存索引。

## 8. 权限边界

推荐拆分运行身份与初始化身份：

- runtime identity：对 read alias 具备 `read`，对 write alias 具备 `write` / `index`，并具备读取 mapping / alias 所需的 metadata 权限。
- bootstrap identity：额外具备 `manage_index_templates`、创建索引与管理 alias 的权限，只在部署阶段或 `create-or-validate` 使用。

应用日志和文档只引用环境变量名称，不记录 API key、用户名或密码。

## 9. 可观测性与健康状态

至少暴露以下指标或等价 telemetry：

- search 请求量、成功率、错误码、P50 / P95 / P99
- bulk 文档数、批次耗时、partial failure 数和 retry 次数
- bootstrap / schema validation 成功状态与失败原因分类
- 当前 read alias、write alias、schemaVersion、embeddingModel、embeddingDimension（不得包含凭据）
- 空召回率、候选数分布和被 metadata / tenant filter 排除的结果量

选择 ES provider 时，schema / alias 校验失败应使 readiness 失败；是否阻止进程启动由 bootstrap mode 决定，但不得报告为健康可接流量。

## 10. 无停机升级

以 128 维 v1 升级到新模型 v2 为例：

1. 新建 template v2，使用新的 `embeddingModel` 与 `embeddingDimension`。
2. template v2 只匹配 `dish-memory-long-term-v002-*`，避免 v1 / v2 模板优先级覆盖。
3. simulate 并创建 `dish-memory-long-term-v002-000001`，暂不切换 write alias。
4. 从 canonical knowledge source 重新 chunk / embedding 并写入 v002；不要复用维度不兼容的旧 embedding。
5. 记录 replay 水位；切换前短暂停止长期知识写入，重放水位后的增量，确保新索引追平。若未来写入量要求不能暂停，再单独引入 outbox / dual-write 迁移机制。
6. 对固定 query-set 运行离线质量与延迟验收。
7. 用一次 `_aliases` 请求把 read / write alias 从 v001 原子切换到 v002，并为新 write target 设置 `is_write_index=true`，随后恢复写入。
8. 观察错误率、空召回率和延迟；需要回滚时先停止写入并处理 v2 切换后的增量，再原子切回 v001，避免静默丢写。
9. 保留 v001 至观察期结束，再由运维流程删除；应用不得自行删除旧索引。

## 11. 验收边界

无真实集群时必须完成：

- template JSON 语法与规范字段测试
- template 与 Java index document 字段集合一致性测试
- read / write alias 使用测试
- `documentType` 顶层提升测试
- bootstrap mode 和 schema mismatch fail-fast 测试
- 单次 `match + knn` 及一致 pre-filter 测试

提供真实集群后再完成：

- template simulate 与创建索引
- alias 原子切换 / 回滚演练
- API key / basic auth、TLS 和最小权限验证
- bulk 部分失败、节点重启、超时与重试验证
- analyzer、boost、`k`、`num_candidates` 的真实 query-set 调优

无集群契约测试不得描述为生产集群验证。

## 12. 官方依据

- Elasticsearch composable index template：`https://www.elastic.co/guide/en/elasticsearch/reference/current/indices-put-template.html`
- template simulate：`https://www.elastic.co/guide/en/elasticsearch/reference/current/simulate-multi-component-templates.html`
- alias 与 `is_write_index`：`https://www.elastic.co/guide/en/elasticsearch/reference/current/aliases.html`
- `dense_vector`：`https://www.elastic.co/docs/reference/elasticsearch/mapping-reference/dense-vector/`
- top-level `query + knn` 与 boost：`https://www.elastic.co/guide/en/elasticsearch/reference/current/search-search.html`
