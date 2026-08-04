# dish-agent 项目认知卡

这是一页版的项目认知卡，适合在准备面试前快速热身，或在深度复盘时先建立稳定骨架。

## 一句话定义

`dish-agent` 是一个面向餐饮 SaaS 的企业级 AI Agent 平台。它不是把 AI 做成聊天插件，而是把菜品问答、订单查询、退款处理、库存与政策查询这些真实业务请求，接入一套可规划、可治理、可回放、可观测的执行链路。

## 它到底解决什么问题

1. 餐饮请求跨知识、跨工具、跨风险等级，不能塞进单体 Agent 黑盒。
2. 高风险动作不能只靠模型决定，必须有策略门禁和人工审批。
3. 业务系统不仅要“回答对”，还要能解释为什么、失败在哪、如何恢复。
4. 检索、记忆、执行和观测都要能独立升级，不能全部压回 prompt。

## 为什么系统必须分层

```text
业务请求入口问题
  -> Gateway + Agent Cluster
治理问题
  -> Control Plane
记忆与知识问题
  -> dish-memory
证据与恢复问题
  -> Execution Runtime
观测与排障问题
  -> Mission Control + Trace Bridge
```

这套分层不是先验设计，而是被真实餐饮业务问题一步步逼出来的。

## 阶段演化要点

| Phase | 真正补上的能力 | 解决的核心问题 |
| --- | --- | --- |
| Phase 1 | 微服务主链与多 Agent 主路径 | 请求如何先稳定接进企业级主链 |
| Phase 2 | Control Plane、Policy、Approval | 高风险动作如何先规划、先判定、先挂起 |
| Phase 3 | `dish-memory`、双层记忆、基础召回 | 记忆与知识如何统一读写和检索 |
| Phase 4 | Execution Runtime、replay、resume | 一次执行如何可回放、可恢复、可解释 |
| Phase 5 | metrics、trace、Mission Control | 运行态证据如何变成可排障、可展示资产 |
| Phase 6 | RAG 2.0（当前） | 餐饮知识检索如何从单路升级到多路召回与重排 |

## 三条黄金业务链路

### 1. 退款审批链

- 业务问题：退款涉及金额、权限、规则和风险
- 关键能力：Policy、Approval、Execution Runtime、trace
- 最能证明：这是可治理的业务 Agent 平台，而不是普通 chatbot

### 2. 菜品 / 政策问答链

- 业务问题：菜单、过敏原、活动规则、退款政策知识结构完全不同
- 关键能力：`dish-memory`、RAG 2.0、chunk / metadata / rerank
- 最能证明：你理解业务知识结构会反向决定检索系统设计

### 3. Runtime / Replay / 排障链

- 业务问题：答错、执行错、超时后如何定位问题
- 关键能力：Execution Runtime、Mission Control、Trace Bridge
- 最能证明：你理解 production AI 系统，而不是一次性 demo

## 现在已经完成了什么

- 微服务主链、Control Plane、双层记忆、Execution Runtime、全链路可观测已经落地
- Phase 1–10 已完成并关闭；当前最值得做的是补真实部署证据，或先规划新的独立 phase，而不是继续扩写历史阶段

## 哪些仍需重新立项或部署验证

- 更强的 Agentic RAG、GraphRAG 与动态执行图语义
- OCR / 视觉模型等真实多模态理解
- 持续 benchmark、在线质量抽样和真实流量灰度联动
- Redis、Neo4j、Elasticsearch 的 ACL、TLS、集群一致性和性能验收

Phase 8–10 的合同与适配边界已经完成，但不得把未接入的外部集群、流量系统或视觉模型说成已经部署。

## 正式文档入口

- 项目定义：[README.md](../../README.md)
- 长期判断：[DESIGN.md](../../DESIGN.md)
- 阶段路线：[docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md](../roadmap/PROJECT_DEVELOPMENT_PLAN.md)
- 历史阶段文档：[docs/prd/](../prd/), [docs/technical/](../technical/), [docs/testing/](../testing/)
- 当前执行态：[docs/context/CURRENT_HANDOFF.md](../context/CURRENT_HANDOFF.md)
- 最近关闭阶段：[docs/phases/phase-10-platform-evaluation/HANDOFF.md](../phases/phase-10-platform-evaluation/HANDOFF.md)
