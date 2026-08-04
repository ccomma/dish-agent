# PROJECT_DEVELOPMENT_PLAN.md

## 路线图原则

本路线图维护的是阶段顺序、阶段目标、退出条件和下一阶段前置依赖，不承担日常任务拆解。具体实现顺序由各 phase 的 `IMPLEMENTATION_PLAN.md` 管理。

阅读历史阶段时，优先把每个 phase 看成一组“问题 -> 阶段文档 -> 代码结果”的演化单元，而不是只看版本号。Phase 1-5 的 `PRD / Technical / Test` 已按当前仓库事实补齐到 `docs/prd/`、`docs/technical/`、`docs/testing/`，用于帮助阅读者在不先钻代码的前提下理解系统是如何演化到今天这套结构的。

## 当前总览

| 阶段 | 主题 | 状态 | 结果定位 |
|------|------|------|---------|
| Phase 1 | 微服务底座与 Agent 主链路 | 已完成 | v2.0 |
| Phase 2 | Control Plane 与审批闭环 | 已完成 | v2.1 |
| Phase 3 | 双层记忆与召回基础 | 已完成 | v2.2 |
| Phase 4 | Execution Runtime 与回放 | 已完成 | v2.3 |
| Phase 5 | 全链路可观测与 Trace Bridge | 已完成 | v2.4-v2.5 |
| Phase 6 | RAG 2.0 | 已完成 | v3.0 |
| Phase 7 | 智能对话引擎 | 已完成 | v3.5 |
| Phase 8 | 用户级记忆与生命周期治理 | 已完成 | v3.5 |
| Phase 9 | 多模态与知识图谱 | 已完成 | v4.0 |
| Phase 10 | 平台化与评测体系 | 已完成 | v4.0+ |

## 优先业务样板

后续阶段的价值判断，优先看它是否让下面这些真实餐饮业务链路更完整、更可信，而不是只看是否引入了新的 AI 名词：

1. 退款申请与治理链
2. 菜品 / 政策问答链
3. 运行态排障与回放链

## 演化主线

从今天回看，`dish-agent` 的已完成阶段并不是“功能列表”，而是三条逐步收紧的建设主线：

1. **主链先跑通**
   - Phase 1 建立 Gateway + Agent Cluster 的最小执行主链
   - Phase 2 把规划、策略、审批从执行链中抽出，形成治理骨架
2. **证据层补齐**
   - Phase 3 把记忆与基础检索统一进 `dish-memory`
   - Phase 4 把执行过程变成可持久化、可回放、可恢复的运行态
3. **运维与展示能力外化**
   - Phase 5 把指标、trace、Mission Control 和 Grafana drill-down 串起来

这三条主线共同决定了为什么项目今天会呈现出 `Gateway -> Control Plane -> Agent Cluster` 的分层，而不是停留在一个会聊天的单体 Agent。

## 已完成阶段摘要

### Phase 1: 微服务底座与 Agent 主链路

完成了 Gateway、Agent Cluster、Dubbo RPC、ReAct 主循环等基础能力，建立了平台最初的执行主干。

这一阶段真正解决的问题是：如何让自然语言请求先进入一个稳定的企业级微服务主链，而不是把所有逻辑塞进单个 Agent 或 Demo 控制器。

退出结果：

- 微服务主架构可运行
- Agent 调用链路成型
- 会话与工具调用主路径可验证

关键文档：

- PRD：`docs/prd/phase-01-microservice-agent-mainline.md`
- Technical：`docs/technical/phase-01-microservice-agent-mainline-technical-design.md`
- Test：`docs/testing/phase-01-microservice-agent-mainline-test-plan.md`

### Phase 2: Control Plane 与审批闭环

把 Planner / Policy / Memory 从执行链路中抽出，形成独立控制面。

这一阶段真正解决的问题是：当业务动作开始涉及风险等级和审批时，系统不能只会“执行”，还必须能在执行前先规划、先判定、先挂起。

退出结果：

- 独立 `dish-control-api` 契约层
- 编排预览、策略门禁、审批恢复链路
- 控制台入口成型

关键文档：

- PRD：`docs/prd/phase-02-control-plane-approval.md`
- Technical：`docs/technical/phase-02-control-plane-approval-technical-design.md`
- Test：`docs/testing/phase-02-control-plane-approval-test-plan.md`

### Phase 3: 双层记忆与召回基础

完成 Redis 时间线与可替换 dense provider 的双层记忆结构，并建立召回解释能力；当前 portable 实现支持 InMemory / Milvus，ES 实现由后续 Phase 6 在同一防腐边界内接入。

这一阶段真正解决的问题是：执行链需要一套统一的“记忆与知识读取入口”，否则 preview、RAG、长期知识和后续治理都只能各自维护私有状态。

退出结果：

- 记忆分层写入策略
- 混合检索基础
- 长期知识预热与召回解释

关键文档：

- PRD：`docs/prd/phase-03-memory-retrieval-foundation.md`
- Technical：`docs/technical/phase-03-memory-retrieval-foundation-technical-design.md`
- Test：`docs/testing/phase-03-memory-retrieval-foundation-test-plan.md`

### Phase 4: Execution Runtime 与回放

补齐执行图、事件流、回放与 Mission Control 观测入口。

这一阶段真正解决的问题是：系统不能只“做成了”，还必须能回答“这次执行到底发生了什么、哪里失败、审批后如何继续”。

退出结果：

- Execution Graph 持久化
- Event Stream 与 replay
- DAG 可视化控制台

关键文档：

- PRD：`docs/prd/phase-04-execution-runtime-replay.md`
- Technical：`docs/technical/phase-04-execution-runtime-technical-design.md`
- Test：`docs/testing/phase-04-execution-runtime-replay-test-plan.md`

### Phase 5: 全链路可观测与 Trace Bridge

把指标、追踪和 Grafana drill-down 链接起来，形成平台级观测底座。

这一阶段真正解决的问题是：即使 execution runtime 已经可回放，如果看不到 metrics、trace 和跨服务 drill-down，平台仍然很难真正生产化，也很难用于教学和面试展示。

退出结果：

- Actuator / Prometheus / Grafana / Tempo 主链路
- Gateway 手工 span
- Mission Control 到 Grafana 的 trace bridge

关键文档：

- PRD：`docs/prd/phase-05-observability-trace-bridge.md`
- Technical：`docs/technical/phase-05-observability-trace-bridge-technical-design.md`
- Test：`docs/testing/phase-05-observability-trace-bridge-test-plan.md`

## 已完成阶段：Phase 6 — RAG 2.0

### 阶段目标

把 `dish-memory` 的检索层从“单路向量检索”升级为“多路召回 + 级联重排 + 动态 TopK + 领域化 chunk 策略”的可扩展底座，并让餐饮业务 RAG 主链收敛到这一统一检索底座。

### 输入

- 已完成的 Phase 3 记忆与召回基础
- 当前 `dish-memory` 的单路向量检索实现
- 已消费的 Agentic RAG 发现结论，作为 future direction input

### 输出

- 稳定的多通道召回基础设施
- 可回退的融合与重排主链路
- 可被后续 phase 复用的 chunk / metadata / cache / index 能力
- 业务 Agent 对统一检索底座的清晰接入边界
- 与 Phase 6 对应的真实 acceptance 证据

### 核心能力

1. BM25 + 向量双路召回
2. RRF 融合
3. 粗排 + 精排 + 动态 TopK
4. 菜单 / 菜谱 / 政策 / FAQ 分类型 chunk 与 metadata
5. 缓存与向量索引优化

### 退出条件

- 主检索链路保持对上兼容
- 双路召回和单路降级都可验证
- 重排与动态 TopK 已接入主链路
- 关键质量与性能指标有真实采样路径
- Phase 6 acceptance 文档能记录真实结果，而非只留模板

### 验收关注点

- Recall / ranking / latency 的验证口径明确
- `MemoryReadService` 调用方无感兼容
- phase 分支、phase package 与 acceptance evidence 保持一致

### 完成结果

- Phase 6 实现与验收提交为 `2b3c294`，已通过 `8719696` 合并到 `main`
- 真实 ES 集群兼容性、权限、TLS、alias 切换和参数调优属于部署环境验收，不阻塞本阶段关闭

### 下一阶段前置依赖

Phase 7 或后续 Agentic RAG 相关工作，默认建立在 Phase 6 已提供的检索基础设施之上。

## 已完成阶段：Phase 7 — 智能对话引擎

### 阶段目标

目标：把点餐问答、多轮澄清、上下文承接和模糊指代处理做成更稳定的对话执行层，并开始引入更强的执行语义增强，让“顾客 / 服务员如何自然地把请求说完整”成为正式能力。

前置依赖：

- 稳定的检索底座
- 更清晰的执行状态与上下文表达

这一阶段主要吸收的长期方向包括：

- 同 store、同 session 的确定性业务槽位补全
- 关键槽位不足时在 planner 前结构化澄清
- 对话轮次短期持久化、失败降级与 trace 证据

阶段输出：

- Gateway 对话上下文解析与澄清门
- `dish-memory` 的 `dialogue_turn` 会话事实
- 对调用方向后兼容的 conversation state
- tenant/session 隔离与完整验收证据

退出条件：

- 本轮显式值优先，历史只补缺失槽位
- 库存、订单和退款的关键槽位缺失不会进入执行链
- memory 不可用时不猜测上下文，写入失败不覆盖业务响应
- Phase 6 检索主链无回归，Phase 7 acceptance 记录真实证据

动态执行节点、通用 fallback/retry graph 和跨 session 用户记忆不并入本阶段，分别留给后续执行语义与 Phase 8。

### 完成结果

- Gateway 已在 routing 与 planning 之间增加确定性上下文解析和澄清门。
- 每个有效请求最多写入一条同 store/session 的短期 `dialogue_turn`，memory 失败不会覆盖业务响应。
- conversation state、缺失槽位、已恢复槽位和低基数指标均已形成可测试合同。
- Phase 6 检索相关模块回归通过；真实 Redis/Nacos/LLM 集成属于部署环境验收。

## 已完成的后续阶段

### Phase 8: 记忆系统升级

目标：把记忆从“会话级可检索”推进到“用户级可复用、可治理、可清理”，为偏好承接、复购引导和推荐提供可信基础。

前置依赖：

- Phase 3 的基础记忆能力
- Phase 6 的检索质量提升

这一阶段主要吸收的长期方向包括：

- session summary 沉淀
- user profile / preference
- 生命周期治理
- 更稳定的跨会话知识承接

实际落地采用 tenant + subject 联合边界：显式白名单 profile 与结构化 session summary 分离治理，无 subject 时不发生用户级读写；Redis 地址提供后可通过 `MEMORY_MODE=redis` 直接接入，真实集群原子 CAS、ACL/TLS 属于部署验收。

### Phase 9: 多模态与知识图谱

目标：引入图谱、多跳关系推理和图文知识输入。

前置依赖：

- 更成熟的检索与评测体系
- 对复杂 query 的清晰收益判断

完成结果：

- tenant-scoped 图谱 RPC、有界 1-3 hop 路径查询与删除合同已落在 `dish-memory`
- 图像资产以 URI、MIME、checksum、alt text 元数据受治理，不虚构 OCR 或视觉模型能力
- in-memory 与 Neo4j HTTP adapter 通过防腐接口隔离，图通道失败不会破坏 canonical retrieval

### Phase 10: 平台化与评测体系

目标：把 Agent 生命周期、工具治理、质量评估、多租户能力、灰度发布和可量化验证平台化。

前置依赖：

- 稳定的执行、记忆、检索与观测底座
- 可复用的指标与验收口径

这一阶段主要吸收的长期方向包括：

- 离线评测集与 benchmark
- 在线质量抽样与趋势对比
- Agent 生命周期与灰度治理
- 多租户质量与运维视图

完成结果：

- release 生命周期、确定性灰度、冻结回滚与 tool catalog 已形成稳定合同
- evaluation 只消费真实 observation，提供确定性的成功率、意图准确率、P95 与样本量报告
- Gateway 管理门面、tenant 隔离、in-memory/Redis seam 与低基数指标已完成

## 路线图关闭状态

Phase 1-10 已全部实施、验收并合并到 `main`，当前没有已批准且仍可执行的 phase。真实 Redis、Neo4j、Elasticsearch、IAM 和流量系统验证属于部署环境验收，不应伪装为仓库内已完成的集群结论。

后续新增能力必须先重新进入产品探索与 `product-plan`，形成新的 phase package，并继续遵循 `PRD -> 技术设计 -> 测试计划 -> 代码实现 -> 验收 -> 合并`，不得直接把下方历史方向当作已批准的 Phase 11。

## 未来方向如何阅读

Phase 7-10 不是把旧历史文档里所有设想原样搬过来，而是把当时尚未完成、但确实有长期价值的方向按问题归属和前置依赖整理后的结果；这些阶段现已完成。

如果某个能力只存在于旧 `technical` 历史说明中，却没有出现在这里或 `DESIGN.md` 的长期演进向量里，默认视为尚未被接受为正式未来规划。

## 关于 Agentic RAG 的位置

Agentic RAG 是建立在 Phase 6 检索底座之上的候选后续方向，不属于任何已关闭 phase 的执行内容。现有 discovery 文档已经被吸收为未来规划输入：

- 产品输入：`docs/discovery/PRODUCT_BRIEF.md`
- 探索性技术草稿：`docs/discovery/AGENTIC_RAG_DESIGN.md`
- 长期决策：`docs/adr/ADR-006-agentic-rag.md`

它的定位是“复用 Phase 6 的检索底座，叠加检索决策层”，而不是与 Phase 6 并行混做。

任何关于 Agentic RAG 的进一步扩展，都应先进入新的 phase planning，而不是回写当前 Phase 6 的执行边界。

┌─────────────────────────────────────────────────────────────────────────┐
│                    RAGChecker 完整评估流程                               │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  步骤1：准备评测集                                                       │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │  问题列表 + 标准答案列表（专家撰写/文档提取/LLM生成）               │   │
│  └─────────────────────────────────────────────────────────────────┘   │
│                          │                                              │
│                          ▼                                              │
│  步骤2：提取信息单元（LLM）                                              │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │  对每个标准答案，用 LLM 提取关键信息单元                            │   │
│  │  输出：[信息单元1, 信息单元2, 信息单元3, ...]                      │   │
│  └─────────────────────────────────────────────────────────────────┘   │
│                          │                                              │
│                          ▼                                              │
│  步骤3：运行检索系统                                                     │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │  对每个问题运行检索，返回 Top-K 上下文                              │   │
│  │  输出：[Chunk_1, Chunk_2, Chunk_3, ...]                           │   │
│  └─────────────────────────────────────────────────────────────────┘   │
│                          │                                              │
│                          ▼                                              │
│  步骤4：蕴含判断（NLI 模型）                                             │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │  对每个信息单元，判断检索上下文是否蕴含该信息                       │   │
│  │  输出：[Entailment, Entailment, Neutral, Contradiction, ...]     │   │
│  └─────────────────────────────────────────────────────────────────┘   │
│                          │                                              │
│                          ▼                                              │
│  步骤5：计算召回率                                                       │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │  Recall = Entailment 数量 / 总信息单元数量                        │   │
│  └─────────────────────────────────────────────────────────────────┘   │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
