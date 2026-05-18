# dish-agent 追问题库

这份文档帮助你在深度复盘之后，把高频追问组织成稳定的答题路线。

使用建议：

1. 先读 [INTERVIEW_PROJECT_COGNITION_CARD.md](INTERVIEW_PROJECT_COGNITION_CARD.md)
2. 再读 [INTERVIEW_DUAL_ROLE_FRAMING.md](INTERVIEW_DUAL_ROLE_FRAMING.md)
3. 最后用本题库练“怎么答、引用哪里、别讲过头”

## AI / Agent 方向

### 1. 这个项目为什么不是普通 chatbot？

- 回答重心
  - 餐饮请求跨知识、跨工具、跨风险等级
  - 退款、库存、政策不能只靠模型临场决定
  - 需要治理、审批、runtime、trace 证据
- 推荐引用文档
  - [DESIGN.md](../../DESIGN.md)
  - [INTERVIEW_MASTER_GUIDE.md](INTERVIEW_MASTER_GUIDE.md)
- 推荐代码锚点
  - `dish-gateway/`
  - `dish-policy/`
  - `dish-memory/`

### 2. 为什么要做多 Agent，而不是一个全能 Agent？

- 回答重心
  - 菜品问答、业务动作、闲聊职责不同
  - 风险等级和工具依赖不同
  - 分层后才能独立升级和排障
- 推荐引用文档
  - [README.md](../../README.md)
  - [phase-01 Technical](../technical/phase-01-microservice-agent-mainline-technical-design.md)
- 推荐代码锚点
  - `dish-agent-dish/`
  - `dish-agent-workorder/`
  - `dish-agent-chat/`

### 3. 你们的 RAG 和 generic RAG 有什么区别？

- 回答重心
  - 餐饮知识结构不同：菜单、菜谱、政策、FAQ 不同切分与检索方式
  - Phase 6 的目标是多路召回、重排、动态 TopK、metadata 驱动
  - 统一 owner 在 `dish-memory`
- 推荐引用文档
  - [phase-06 PRD](../prd/phase-06-rag-2.0.md)
  - [phase-06 Technical](../technical/phase-06-rag-technical-design.md)
- 推荐代码锚点
  - `dish-memory/src/main/java/com/example/dish/memory/retrieval/`
  - `dish-agent-dish/src/main/java/com/example/dish/rag/`

### 4. 你如何保证高风险动作安全？

- 回答重心
  - allow / deny / require approval
  - approval 挂起与恢复
  - trace 与 runtime 证据
- 推荐引用文档
  - [phase-02 PRD](../prd/phase-02-control-plane-approval.md)
  - [phase-04 Technical](../technical/phase-04-execution-runtime-technical-design.md)
- 推荐代码锚点
  - `dish-policy/src/main/java/com/example/dish/policy/support/PolicyRuleEngine.java`
  - `dish-gateway/src/main/java/com/example/dish/gateway/service/impl/ExecutionResumeServiceImpl.java`

### 5. 这个项目最能体现你 AI 能力的地方是什么？

- 回答重心
  - 不是接了 LLM，而是把 AI 放进真实餐饮执行链
  - 关键在检索、治理、runtime、observability 的组合
  - 三条黄金链：退款审批、菜品政策问答、运行态排障
- 推荐引用文档
  - [INTERVIEW_GUIDE.md](INTERVIEW_GUIDE.md)
  - [INTERVIEW_PROJECT_COGNITION_CARD.md](INTERVIEW_PROJECT_COGNITION_CARD.md)

## Java 后端 / 架构方向

### 6. 为什么要拆成 Gateway、Control Plane、Agent Cluster？

- 回答重心
  - 入口编排、治理、执行职责不同
  - 避免单体 Agent 黑盒
  - 让检索、策略、执行、观测能独立演进
- 推荐引用文档
  - [DESIGN.md](../../DESIGN.md)
  - [PROJECT_DEVELOPMENT_PLAN.md](../roadmap/PROJECT_DEVELOPMENT_PLAN.md)
- 推荐代码锚点
  - `dish-gateway/`
  - `dish-control-api/`
  - `dish-planner/`
  - `dish-policy/`

### 7. 为什么 `dish-memory` 要单独做成服务？

- 回答重心
  - 统一记忆读写和 retrieval owner
  - 避免 Agent 直接依赖 Redis / Milvus
  - 便于控制面和业务链共享读取能力
- 推荐引用文档
  - [phase-03 Technical](../technical/phase-03-memory-retrieval-foundation-technical-design.md)
  - [phase-06 Technical](../technical/phase-06-rag-technical-design.md)
- 推荐代码锚点
  - `dish-control-api/.../memory/`
  - `dish-memory/.../service/impl/`

### 8. Execution Runtime 解决了什么工程问题？

- 回答重心
  - 一次执行不能只活在请求线程里
  - persisted graph + event replay + projector
  - approval 后能恢复，失败后能回放
- 推荐引用文档
  - [phase-04 PRD](../prd/phase-04-execution-runtime-replay.md)
  - [phase-04 Technical](../technical/phase-04-execution-runtime-technical-design.md)
- 推荐代码锚点
  - `dish-control-api/.../execution/`
  - `dish-memory/.../runtime/`
  - `dish-gateway/.../ExecutionResumeServiceImpl.java`

### 9. 你们是怎么做可观测性的？

- 回答重心
  - execution metrics
  - HTTP `X-Trace-Id` / Dubbo `traceId` / MDC 透传
  - Mission Control 到 Grafana / Tempo 的 trace bridge
- 推荐引用文档
  - [phase-05 Technical](../technical/phase-05-observability-trace-bridge-technical-design.md)
  - [ops/observability/README.md](../../ops/observability/README.md)
- 推荐代码锚点
  - `dish-gateway/.../observability/`
  - `dish-gateway/.../TraceIdFilter.java`
  - `ops/observability/`

### 10. 你们为什么不用单体应用先做快一点？

- 回答重心
  - 真实业务里治理、检索、执行、观测升级节奏不同
  - 早拆服务不是为了炫技，而是为了保证后续 phase 可演进
  - Java / Spring / Dubbo 更贴近企业餐饮 SaaS 的长期集成现实
- 推荐引用文档
  - [README.md](../../README.md)
  - [DESIGN.md](../../DESIGN.md)
  - [docs/adr/ADR-001-java-spring-over-python.md](../adr/ADR-001-java-spring-over-python.md)

## 不要讲过头的地方

1. 不要把 Agentic RAG、GraphRAG、多模态说成已完成
2. 不要把旧 `architecture` 文档里的长期设想说成历史事实
3. 不要把 generic AI 名词当成业务价值本身
4. 不要把项目讲成“只有 Java 工程”，也不要讲成“只有 AI 概念”

## 复盘检查清单

如果你在回答某个问题时：

- 频繁回到代码才能组织主线
- 分不清哪些是已完成、哪些是未来方向
- 说不清某个技术点到底解决什么业务问题

说明应该先回到：

- [INTERVIEW_PROJECT_COGNITION_CARD.md](INTERVIEW_PROJECT_COGNITION_CARD.md)
- [INTERVIEW_MASTER_GUIDE.md](INTERVIEW_MASTER_GUIDE.md)
- [INTERVIEW_DUAL_ROLE_FRAMING.md](INTERVIEW_DUAL_ROLE_FRAMING.md)
