# dish-agent

面向餐饮 SaaS 场景的企业级 AI Agent 平台。项目以 Java / Spring / Dubbo 微服务为基础，把自然语言请求接入规划、策略、记忆、审批和多 Agent 执行链路。

## 项目状态

- 已完成：微服务底座、Control Plane、双层记忆、Execution Runtime、全链路可观测
- 已完成：Phase 6 `RAG 2.0` 已实施、验收并合并到 `main`
- 已完成：Phase 7 `智能对话引擎` 已实施并通过阶段验收
- 已完成：Phase 8 `用户级记忆与生命周期治理`
- 已完成：Phase 9 `多模态资产与知识图谱`
- 已完成：Phase 10 `平台化与评测体系` 已实施、验收并合并到 `main`
- 当前状态：Phase 1-10 路线图已关闭，无已批准的待执行阶段
- 最近加固：用户记忆 TTL、图谱删除 trace、质量报告缺失语义，以及 Redis 历史载荷的版本化 JSON 与精确反序列化白名单已完成审查修复

## 阅读路径

### 我想快速理解项目

1. 本文档
2. [DESIGN.md](DESIGN.md)
3. [docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md](docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md)

### 我想系统理解项目是如何演化出来的

1. [docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md](docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md)
2. `docs/prd/` 中的 Phase 1-5 历史阶段 PRD
3. [docs/technical/README.md](docs/technical/README.md)
4. `docs/testing/` 中的历史阶段测试计划
5. [docs/interview/INTERVIEW_MASTER_GUIDE.md](docs/interview/INTERVIEW_MASTER_GUIDE.md)

如果你只想先抓住全貌，再进入深度复盘：

1. [docs/interview/INTERVIEW_PROJECT_COGNITION_CARD.md](docs/interview/INTERVIEW_PROJECT_COGNITION_CARD.md)
2. [docs/interview/INTERVIEW_MASTER_GUIDE.md](docs/interview/INTERVIEW_MASTER_GUIDE.md)

### 我想开始继续开发

1. 如果通过 agent 续接：先读 [AGENTS.md](AGENTS.md) 或 [CLAUDE.md](CLAUDE.md)
2. [docs/context/CURRENT_HANDOFF.md](docs/context/CURRENT_HANDOFF.md)
3. [docs/process/DEVELOPMENT_FLOW.md](docs/process/DEVELOPMENT_FLOW.md)
4. [docs/phases/phase-10-platform-evaluation/HANDOFF.md](docs/phases/phase-10-platform-evaluation/HANDOFF.md)

### 我想看最近完成阶段设计细节

- [docs/prd/phase-10-platform-evaluation.md](docs/prd/phase-10-platform-evaluation.md)
- [docs/technical/phase-10-platform-evaluation-technical-design.md](docs/technical/phase-10-platform-evaluation-technical-design.md)
- [docs/testing/phase-10-platform-evaluation-test-plan.md](docs/testing/phase-10-platform-evaluation-test-plan.md)
- [docs/phases/phase-10-platform-evaluation/IMPLEMENTATION_PLAN.md](docs/phases/phase-10-platform-evaluation/IMPLEMENTATION_PLAN.md)
- [docs/phases/phase-10-platform-evaluation/ACCEPTANCE.md](docs/phases/phase-10-platform-evaluation/ACCEPTANCE.md)

`docs/` 目录的 ownership 与辅助目录规则见 [docs/README.md](docs/README.md)。

## 架构概览

```text
HTTP / Dashboard
  -> dish-gateway
  -> Control Plane
     -> dish-planner
     -> dish-policy
     -> dish-memory
  -> agent cluster
     -> dish-agent-dish
     -> dish-agent-workorder
     -> dish-agent-chat

dish-memory
  -> Redis / InMemory（会话、用户记忆、运行态、平台治理）
  -> portable hybrid（InMemory / Milvus dense + canonical BM25 + RRF）
  -> Elasticsearch（单次 match + knn）
  -> Neo4j / InMemory（tenant-scoped knowledge graph）
```

## 模块职责

- `dish-gateway`：HTTP 入口、会话绑定、对话上下文解析与澄清、执行编排、控制面查询、结果聚合
- `dish-control-api`：Gateway 与 Control Plane 的稳定 RPC 契约
- `dish-planner`：执行规划与节点图构建
- `dish-policy`：风险判定、放行 / 审批决策
- `dish-memory`：会话记忆、用户 profile/summary、长期知识混合检索、tenant-scoped 知识图谱与图文资产元数据、execution runtime 持久化
- `dish-agent-dish`：菜品知识问答与 RAG 主路径
- `dish-agent-workorder`：库存、订单、退款等业务动作
- `dish-agent-chat`：非垂直知识依赖的闲聊路径
- `dish-common`：跨模块共享契约、上下文与基础执行支撑

## 关键约束

1. Gateway 只依赖 `dish-control-api`，不直接依赖 Provider 实现模块。
2. Agent 之间不直接通信，统一经 Gateway 编排。
3. 记忆读写统一走 `dish-memory`，Agent 不直接操作底层存储。
4. 高风险业务动作需经 policy 判定，必要时进入审批闭环。
5. 追踪规范统一为 HTTP `X-Trace-Id`、Dubbo attachment `traceId`、日志 `traceId=%X{traceId}`。
6. 外部存储通过 `dish-memory` 内部端口和 adapter 隔离；没有真实集群时验证合同，不伪造集群兼容性或性能结论。

## 本地开发

### 长期知识检索 provider

默认 `MEMORY_LONG_TERM_SEARCH_PROVIDER=portable`：InMemory / Milvus dense 通道与 canonical BM25 在应用层 RRF 融合。切换为 `elasticsearch` 后，`dish-memory` 使用单次 ES `match + knn` 混合请求，不依赖 ES 原生 RRF：

```bash
MEMORY_LONG_TERM_SEARCH_PROVIDER=elasticsearch \
ELASTICSEARCH_BASE_URL=https://elasticsearch:9200 \
ELASTICSEARCH_CA_CERTIFICATE=/etc/dish-agent/certs/elasticsearch-ca.crt \
MEMORY_ELASTICSEARCH_READ_ALIAS=dish-memory-long-term-read \
MEMORY_ELASTICSEARCH_WRITE_ALIAS=dish-memory-long-term-write \
MEMORY_ELASTICSEARCH_BOOTSTRAP_MODE=validate \
mvn spring-boot:run -pl dish-memory -s settings-test.xml
```

生产环境先按 [Elasticsearch 长期知识索引契约](docs/technical/elasticsearch-long-term-index-contract.md) 安装 template 并创建物理索引与别名，再配置 API key 或 basic auth、CA、analyzer 以及 `k` / `num_candidates` / boost。`validate` 为生产默认；`create-or-validate` 仅用于本地或演示环境。当前仓库测试证明 template、bootstrap 与 adapter 契约，不代表真实集群性能结论。

### 环境要求

- Java 17+
- Maven 3.6+
- Docker

### 对话上下文配置

- `CONVERSATION_CONTEXT_MAX_TURNS`：同 store/session 最多读取的最近对话轮次，默认 `12`。
- `CONVERSATION_TURN_MAX_CONTENT_LENGTH`：单条 `dialogue_turn` 内容上限，默认 `512`。
- `MEMORY_DIALOGUE_TURN_TTL`：Redis 专用对话时间线的保留周期，默认 `12h`，必须为正数。
- 对话事实统一通过 `dish-memory` 的 Dubbo 契约读写；真实 Redis、Nacos 与服务地址按部署环境提供。

### 常用命令

```bash
# 微服务主线编译
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml

# 全量测试
mvn test -s settings-test.xml

# dish-memory 定向测试
mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false
```

如果需要验证 `langchain4j-demo` 的真实外部模型链路，需显式开启：

```bash
RUN_LANGCHAIN4J_DEMO_INTEGRATION=true mvn test -pl langchain4j-demo -s settings-test.xml
```

## 仓库结构

```text
dish-agent/
├── dish-common/
├── dish-control-api/
├── dish-gateway/
├── dish-planner/
├── dish-policy/
├── dish-memory/
├── dish-agent-dish/
├── dish-agent-workorder/
├── dish-agent-chat/
├── docs/
├── DESIGN.md
├── README.md
├── AGENTS.md
└── CLAUDE.md
```

## 相关文档

- [docs/adr/ADR-003-multi-recall-fusion.md](docs/adr/ADR-003-multi-recall-fusion.md)
- [docs/adr/ADR-007-search-provider-anti-corruption-and-elasticsearch-hybrid.md](docs/adr/ADR-007-search-provider-anti-corruption-and-elasticsearch-hybrid.md)
- [docs/adr/ADR-006-agentic-rag.md](docs/adr/ADR-006-agentic-rag.md)
- [docs/PERFORMANCE_OPTIMIZATION.md](docs/PERFORMANCE_OPTIMIZATION.md)
- [ops/observability/README.md](ops/observability/README.md)
