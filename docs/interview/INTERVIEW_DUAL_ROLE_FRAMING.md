# dish-agent 双岗位讲法表

这份文档帮助你把同一套项目事实，分别讲成：

- AI 应用 / Agent 工程语境
- Java 后端 / 架构语境

原则只有一个：**不改变事实，只改变讲述重心。**

## 使用方式

1. 先读 [INTERVIEW_PROJECT_COGNITION_CARD.md](INTERVIEW_PROJECT_COGNITION_CARD.md)
2. 再读本表，把每个能力点在两种岗位语境下都讲顺
3. 最后回到 [INTERVIEW_GUIDE.md](INTERVIEW_GUIDE.md) 和 [INTERVIEW_QUESTION_BANK.md](INTERVIEW_QUESTION_BANK.md) 组织完整回答

## 同一事实，两种讲法

| 能力点 | AI / Agent 语境 | Java 后端 / 架构语境 | 正式文档锚点 |
| --- | --- | --- | --- |
| Gateway + Agent Cluster | 自然语言请求先进入统一执行链，再分派给不同 Agent | 入口编排层与业务执行层解耦，避免单体控制器黑盒 | [README.md](../../README.md), [DESIGN.md](../../DESIGN.md) |
| Control Plane | 把规划、策略、审批抽成治理骨架，限制高风险动作自治 | 通过独立 API 契约和服务分层，把 orchestration 与 governance 解耦 | [phase-02 PRD](../prd/phase-02-control-plane-approval.md), [phase-02 Technical](../technical/phase-02-control-plane-approval-technical-design.md) |
| `dish-memory` | 统一记忆与检索底座，支撑 RAG、memory hit、解释性 | 独立读写服务、稳定 Dubbo 契约、存储适配与 retrieval orchestration | [phase-03 PRD](../prd/phase-03-memory-retrieval-foundation.md), [phase-03 Technical](../technical/phase-03-memory-retrieval-foundation-technical-design.md) |
| RAG 2.0 | 面向餐饮知识结构的多路召回、重排、动态 TopK | 统一 retrieval owner、模块边界收敛、渐进迁移策略 | [phase-06 PRD](../prd/phase-06-rag-2.0.md), [phase-06 Technical](../technical/phase-06-rag-technical-design.md) |
| Policy / Approval | 划清 AI 能辅助到哪里、AI 能自主决定到哪里 | 风险门禁、挂起恢复、状态流转与控制台查询的后端治理链 | [DESIGN.md](../../DESIGN.md), [phase-02 Technical](../technical/phase-02-control-plane-approval-technical-design.md) |
| Execution Runtime | 为每次执行保留证据链、回放和恢复能力 | snapshot + event replay + projector 的运行态模型 | [phase-04 PRD](../prd/phase-04-execution-runtime-replay.md), [phase-04 Technical](../technical/phase-04-execution-runtime-technical-design.md) |
| Mission Control / Trace Bridge | 出问题后能定位是检索、策略、执行还是工具问题 | metrics、traceId 透传、Grafana / Tempo drill-down 观测底座 | [phase-05 PRD](../prd/phase-05-observability-trace-bridge.md), [phase-05 Technical](../technical/phase-05-observability-trace-bridge-technical-design.md) |
| 多 Agent 分层 | 菜品问答、业务动作、闲聊不该由一个 Agent 混做 | 服务边界清晰，避免模块职责漂移和升级互相牵连 | [README.md](../../README.md), [DESIGN.md](../../DESIGN.md) |

## 三条黄金链路怎么换语境

### 退款审批链

- AI / Agent 语境
  - 强调：高风险动作治理、approval、人机边界、证据链
- 后端 / 架构语境
  - 强调：状态流转、控制面契约、恢复链、可审计执行

### 菜品 / 政策问答链

- AI / Agent 语境
  - 强调：餐饮知识结构、RAG、chunk、rerank、解释性
- 后端 / 架构语境
  - 强调：统一检索 owner、调用边界、兼容迁移、性能与降级

### Runtime / Replay / 排障链

- AI / Agent 语境
  - 强调：production AI 需要可解释、可回放、可治理
- 后端 / 架构语境
  - 强调：runtime state、事件流、投影、控制台查询与 tracing

## 面试时的重心切换建议

### 对 AI / Agent 岗

优先多讲：

- 为什么不是 generic chatbot
- 为什么检索和治理要先做底座
- 为什么 runtime / observability 是生产 AI 的核心能力

少讲但不要不讲：

- 具体 RPC / 存储适配细节

### 对 Java 后端 / 架构岗

优先多讲：

- 服务边界
- 契约稳定性
- 状态模型
- 可观测性与排障链
- 为什么这样拆模块

少讲但不要不讲：

- 模型名词或泛 AI 概念堆砌

## 推荐配套阅读

- [INTERVIEW_GUIDE.md](INTERVIEW_GUIDE.md)
- [INTERVIEW_QUESTION_BANK.md](INTERVIEW_QUESTION_BANK.md)
- [INTERVIEW_PHASE_PLAN.md](INTERVIEW_PHASE_PLAN.md)
