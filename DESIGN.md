# DESIGN.md

## 产品定义

`dish-agent` 是面向餐饮 SaaS 场景的企业级 AI Agent 平台。它的目标不是做通用聊天机器人，而是把点餐、查菜、订单查询、退款处理、库存检索、政策问答等高频业务动作，组织成可规划、可审计、可回放、可持续演进的多 Agent 系统。

## 目标用户

- 一线门店角色：服务员、店长、顾客
- 中后台角色：运营、总部知识维护人员
- 平台工程角色：负责治理 Agent、RAG、审批、记忆和可观测性的研发与运维团队

## 核心痛点

1. 餐饮业务请求天然跨知识、跨工具、跨风险等级，单一 Agent 容易把规划、检索、执行和风控混在一起。
2. 业务链路里既有低风险高频问答，也有退款、库存、合规等高风险动作，不能只靠一层 prompt 决策。
3. 业务方需要的不只是回答正确，还要能追溯为什么这样答、为什么这样做、出了问题怎么回放。
4. 随着能力演进，检索、记忆、规划和可观测性都需要独立升级，不能把所有变化都压回单体对话链路。

## 北极星

在不牺牲业务安全和系统可控性的前提下，让餐饮业务中的自然语言请求可以稳定地进入标准业务链路，并留下完整的执行、审批、记忆和观测证据。

## 差异化

1. 平台把语言理解接到了真实业务执行链路，而不止是知识问答。
2. 平台把风险判定、审批闭环、执行回放和 trace 证据视为一等能力。
3. 平台允许检索、记忆、规划、执行和观测按 phase 独立演进，而不是一开始就追求全自主 Agent。

## 为什么是这条路线

### 为什么不是通用聊天机器人

餐饮 SaaS 的核心价值不在“多会聊天”，而在“能不能把请求可靠地接入真实业务系统”。如果只做成通用聊天机器人：

- 问答、执行、审批、回放会混成一个黑盒
- 高风险动作很难证明是谁决定、为什么决定
- 业务知识、工具调用和风险治理无法独立升级

因此 `dish-agent` 选择的是“业务执行平台化”路线，而不是“更像人聊天”路线。

### 为什么不是单体 Agent

单体 Agent 在早期看起来实现更快，但会把规划、检索、策略、执行、审批、记忆和观测全部耦合在一起。对餐饮业务这种高频、跨工具、跨风险等级场景，这种耦合会很快带来三个问题：

1. 某一层能力升级时，很容易牵动整条链路。
2. 很难回答“这次失败是检索问题、策略问题还是执行问题”。
3. 高风险动作没有天然的独立治理边界。

因此平台优先采用 Gateway + Control Plane + Agent Cluster 的分层结构。

### 为什么不是一开始就全面 Agentic 化

Agentic 路线的上限更高，但前提是检索、记忆、策略、审批和运行态观测都已经足够稳定。在平台建设初期，更重要的是先把：

- 请求到执行的主链路
- 风险识别与人工审批
- 运行态回放与 trace 证据
- RAG 与 memory 的基础设施

做成稳定、可验证、可回放的底座。只有底座稳定后，更强的自主决策才值得叠加。

## 长期判断

1. `dish-agent` 的核心价值在于业务执行平台化，而不是单点 prompt 技巧。
2. 检索、规划、策略、执行、审批、记忆、观测必须分层建设，避免把复杂度堆回单一 Agent。
3. 智能能力应渐进增强：先把固定链路做稳，再引入更强的检索和决策层。
4. 高风险业务必须把 AI 能做 与 AI 能自主决定 区分开，默认保留人工审批与降级路径。
5. 对餐饮 SaaS 而言，可追溯性、可运营性和可治理性比“极限自主性”更有长期商业价值。
6. 一个能稳定接业务系统的 Agent 平台，比一个偶尔惊艳但不可控的自治体更值得长期投资。

## 为什么系统会长成今天这样

如果只看今天的模块树，`dish-agent` 很容易被误解成“为了分层而分层”。但从阶段演化看，这套结构其实是被真实业务问题一步步逼出来的。

### Phase 1 先解决“能不能稳定接住业务请求”

项目最初面对的问题不是检索质量，也不是评测体系，而是餐饮业务请求如何先进入一条稳定的企业级主链。因此第一步必须是：

- 统一 Gateway 入口
- 独立 Agent Cluster
- 最小可用的路由、执行和响应聚合

这一步确立了系统的最初形态：平台首先是一个**业务执行主链**，不是一个独立悬浮在业务系统外面的聊天层。

### Phase 2 再解决“高风险动作不能只靠模型自己决定”

一旦系统开始处理退款、工单、订单等高风险动作，就不能再把规划、策略和审批塞在执行链内部。因此第二步必须把：

- Planner
- Policy
- Approval

抽成独立控制面。
这一步确立了平台最关键的治理哲学：

- AI 可以帮助做很多事
- 但 AI 能执行 与 AI 能最终决定 不是一回事

### Phase 3 和 Phase 4 解决“系统不能只有结果，还要有证据”

如果只有“最后返回了什么”，系统仍然很难解释、调试和教学。因此后两步分别补了两种证据层：

- Phase 3：记忆与知识证据
- Phase 4：运行态与事件回放证据

这两步叠加后，平台开始具备一种很重要的气质：

- 不只是能答
- 还知道自己答过什么、执行过什么、后续怎么继续

### Phase 5 解决“证据必须能被人看见和使用”

即使 runtime 和 replay 已经存在，如果它们只留在代码和存储里，平台仍然不够生产化，也不够有教学价值。所以 Phase 5 继续把：

- metrics
- trace
- dashboard
- trace bridge

做成可直接排障、演示和讲解的表面能力。

### Phase 6 至 Phase 8 继续解决“知识与上下文如何稳定进入执行链”

Phase 6 把长期知识检索收敛到 `dish-memory` 的混合检索边界；Phase 7 则把同一会话的业务槽位承接固定在 Gateway，并在 planning 前增加确定性澄清门。两者共同保证：知识召回、会话事实和高风险执行不会重新混回单个 Agent。

Phase 7 的稳定边界是：Gateway 决定是否补全与澄清，`dish-memory` 保存同 store/session 的 `dialogue_turn` 事实。Phase 8 在此之上增加 tenant + subject 身份边界：显式 profile 与结构化 session summary 由 `dish-memory` 统一治理，Gateway 只装配白名单偏好和提交确定性摘要；无 subject 时仍保持 session-only。

### 已完成阶段共同推出今天的稳定分层

因此今天的分层不是预设出来的，而是顺着问题自然沉淀出来的：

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

这也是为什么项目的长期方向始终强调：

- 先把底层证据链、治理链和执行链做稳
- 再谈更强的自主决策层

## 非目标

- 不做通用娱乐型 Chatbot
- 不替代人工进行高风险最终决策
- 不在当前产品阶段追求实时语音 / 视频理解
- 不在检索基础设施尚未稳定前提前全面 Agentic 化

## 产品边界

### 系统边界

`dish-agent` 以 Gateway 编排、Control Plane 治理、Agent Cluster 执行为稳定主架构：

```text
HTTP / UI
  -> dish-gateway
  -> control plane (planner / policy / memory)
  -> agent cluster (dish / workorder / chat)
```

### 业务边界

- 平台负责理解请求、规划执行、治理风险、检索知识、回写运行态
- 业务数据访问通过既定后端网关和工具层完成
- 高风险动作必须经 policy 判定，需要时进入审批闭环

### 用户价值边界

- 对一线门店角色，价值首先是“少出错、能完成、能解释”，而不是“尽可能像真人”
- 对总部与运营角色，价值首先是“知识可维护、行为可审计、风险可治理”
- 对平台工程角色，价值首先是“模块可替换、链路可观测、能力可渐进升级”

## 代表性业务样板

这些业务样板不是新的执行态 phase，而是最能代表平台真实价值的典型链路。它们帮助后续 phase 评估“某项能力是否真的在支撑餐饮业务”。

### 1. 退款申请与治理链

- 业务问题：顾客退款请求涉及金额、规则、角色权限和风险判定，不能只靠模型直接决定
- 平台要求：请求理解、policy 判定、approval 闭环、执行结果和 trace 证据必须串成完整链路
- 边界说明：平台层审批解决的是“Agent 是否允许继续发起该业务动作”，不替代下游交易/工单系统自己的退款业务审核状态机
- 价值重点：体现可治理性优先于极限自治

### 2. 菜品 / 政策问答链

- 业务问题：菜品、做法、辣度、过敏原、活动规则、退款政策等知识结构差异很大
- 平台要求：检索层必须支持分类型 chunk、metadata、双路召回、重排和降级
- 价值重点：体现餐饮业务知识结构会反向决定 RAG 基础设施

### 3. 运行态排障与回放链

- 业务问题：当回答错误、执行失败或链路超时时，需要快速判断问题出在检索、策略、执行还是工具
- 平台要求：Execution Runtime、trace、事件流和可观测入口必须保持完整
- 价值重点：体现 production 可运维性，而不是一次性 demo 成功

### 长期演进边界

- Phase 6–10 已补齐混合检索、多轮上下文、用户记忆、知识图谱和基础平台评测治理
- 后续可以演进到更强的检索决策、执行图语义、真实多模态理解和持续质量运营
- 新方向仍必须先证明业务收益，并建立独立 phase package，不能把探索设想直接当成当前能力

## 长期演进向量

为了避免把未来方向重新混回历史阶段文档，这里同时明确已完成边界与仍需重新立项的方向。

### 0. 可治理的多轮对话

自然对话不能绕过业务治理链。多轮上下文首先用于补齐同一 session 内的业务参数，并在信息不足时触发澄清；它不应成为直接跳过 planner、policy 或 approval 的捷径。Gateway 拥有对话解析与澄清决策，`dish-memory` 保存会话事实，业务 Agent 只消费已经解析的上下文。

### 1. 执行语义增强

当前系统已经具备：

- 结构化 `ExecutionPlan`
- persisted runtime
- approval resume / reject

但更强的执行语义仍未正式落地，例如：

- `SUB_PLAN`
- `PARALLEL_FANOUT`
- 动态边选择
- 更复杂的 fallback / retry graph

这些方向成立的前提已经具备，但它们属于后续执行层增强，而不是历史 Phase 1 或 Phase 4 已经完成的事实。

### 2. 用户级记忆与更丰富的记忆生命周期

Phase 8 完成后，当前系统已经具备：

- 会话时间线与短期记忆写入
- 长期知识向量检索
- retrieval explanation
- tenant-scoped user profile / preference
- 不含原始对话的结构化 session summary
- profile/summary 的版本、TTL 与按 subject 幂等删除

仍未纳入当前边界的是跨 tenant 合并、敏感属性推断、自动营销和跨门店复用；这些能力不能仅凭 subjectId 相同就启用。

### 3. 质量治理与平台化运维

当前系统已经具备：

- execution runtime
- Mission Control
- metrics / trace / starter stack
- tenant-scoped release 生命周期、确定性灰度与冻结回滚合同
- tool catalog 授权边界
- 基于真实 observation 的确定性 evaluation report

仍需重新立项的方向包括持续 benchmark 资产、在线质量抽样与趋势对比、真实流量系统联动，以及面向运营人员的完整生命周期控制台。Phase 10 证明了治理合同和适配边界，不代表这些外部运营系统已经部署。

## 阶段化能力地图

为了让阅读者不先钻代码也能快速建立整体认知，可以把当前已完成主线理解成下面八个能力层：

1. **业务入口层**
   - 对应 Phase 1
   - 负责接请求、判意图、选 Agent、聚合结果
2. **治理控制层**
   - 对应 Phase 2
   - 负责计划预览、风险门禁、审批票据和恢复入口
3. **记忆与知识层**
   - 对应 Phase 3
   - 负责会话时间线、长期知识和基础召回解释
4. **运行态证据层**
   - 对应 Phase 4
   - 负责 graph snapshot、事件流、latest / graph / replay 读模型
5. **平台观测层**
   - 对应 Phase 5
   - 负责 metrics、trace、Mission Control 与 Grafana bridge
6. **混合检索与对话层**
   - 对应 Phase 6–7
   - 负责 portable / ES 混合检索、重排、同 session 上下文补全与确定性澄清
7. **用户记忆与知识关系层**
   - 对应 Phase 8–9
   - 负责 tenant + subject 生命周期治理、结构化 summary、图文资产元数据和受限图遍历
8. **平台治理与评测层**
   - 对应 Phase 10
   - 负责 release、tool catalog、确定性灰度与 observation 驱动的质量报告

这些能力叠起来之后，项目具备“可作为 AI / Agent 面试项目”的说服力：它展示的不是某个 prompt 技巧，而是一整套从理解、治理、检索、执行、记忆、图谱到评测和观测的餐饮业务平台化能力。

## 设计原则

1. 安全优先：风险识别、审批门禁、可回放优先于功能激进度。
2. 分层清晰：业务执行、治理决策、存储适配、观测链路各自归位。
3. 渐进增强：先建立稳定基础设施，再叠加更复杂的智能层。
4. 兼容演进：在不明确要求破坏式变更前，优先保持公共接口稳定。
5. 可观测与可解释：每次规划、策略、召回、执行都应可追踪。
6. 多租户隔离：门店、品牌、知识和业务数据按租户隔离。

## 风险原则

1. 不把高风险动作默认交给自主决策链路，优先保留 policy 与 approval 兜底。
2. 不把探索性方向直接升级为当前执行态；必须先回写 owning layer。
3. 不把 phase 文档写成已完成的假象；acceptance 只记录真实证据。
4. 不为了 future vision 提前污染当前 phase 范围。
5. 不为了追求“更智能”的观感而牺牲业务链路的解释性、可观测性和回放能力。
6. 不把跨阶段性能、观测、缓存等长期策略误当成某个 phase 的局部技术契约。

## 关键取舍

### 可治理性优先于极限自治

平台接受更慢一点、更保守一点的决策链路，只要它换来更清晰的风险边界、审批兜底和证据保留。

### 分层演进优先于单点炫技

平台不把能力进化寄托在某个模型或某个 prompt 的瞬时表现上，而是优先建设可替换、可观测、可验证的层次。

### 业务闭环优先于 demo 漂亮

优先保证菜品、订单、退款、库存、政策等真实业务链路能稳定落地，而不是为了展示更强“智能感”提前引入过多不可控变量。

## 稳定架构约束

这些约束属于长期有效的系统边界，应在阶段规划、技术设计和代码实现时反复对照。

### 跨模块稳定约束

1. Gateway 只依赖 `dish-control-api`，不直接依赖任何 Provider 实现模块。
2. Agent 之间不直接通信，统一经 Gateway 编排。
3. 记忆读写统一走 `dish-memory` Dubbo 接口，Agent 不直接访问 Redis、Elasticsearch、Milvus 或其他检索 provider。
4. 高风险动作默认经 Policy / Approval 链路治理。
5. 全链路必须保持 trace 透传：HTTP `X-Trace-Id`、Dubbo attachment `traceId`、日志 `traceId=%X{traceId}`。

### 模块分层约束

#### dish-memory

- `service.impl` 只保留 Dubbo Provider 门面职责。
- `knowledge` 定义长期知识 provider 防腐端口及 ES / portable adapter；`storage` 负责 Redis、内存和 portable dense 存储细节。Elasticsearch、Milvus 等产品细节不得越过 `dish-memory` 内部 seam。
- `graph` 定义 tenant-scoped 图谱服务、受限多跳遍历与 GraphStorePort；Neo4j 产品细节不得进入 Gateway 或 Agent。
- `platform` 负责 tenant-scoped release、tool catalog 和 evaluation 证据；真实流量切换仍由部署系统显式接线。
- `retrieval` 负责召回编排、混合检索、排序、解释与结果组装。
- `runtime` 负责 execution runtime 的 graph 投影和状态演算。
- `support` 只保留 memory 模块强语义支撑。
- Redis 持久化事实统一采用带 `schemaVersion` 的 JSON envelope；历史 Java 序列化值只允许通过精确类型、载荷大小、深度和引用数限制读取。
- `approval` 负责审批票据装配、审批决策应用、审批时间线写入。
- `storage.UserMemoryStorage` 负责 user profile 与结构化 session summary 的内存/Redis 适配、TTL 和 tenant + subject 隔离。

#### dish-planner / dish-policy

- `service.impl` 只保留 Dubbo Provider 门面职责和规则编排入口。
- 较复杂的规则图构建与规则判断应下沉到 `support`。

#### dish-agent-dish / dish-agent-workorder / dish-agent-chat

- Provider 门面类只负责 Dubbo 对外入口和最小参数整理。
- Agent / ReAct 类负责上下文整理、步骤编排、最终响应转换。
- `tools` 只提供业务动作入口，`backend` 只负责数据源适配，`rag` 只负责知识预热、检索、重排、生成。

#### dish-gateway

- `controller` 只保留 HTTP 入参与响应出参处理。
- `service.impl` 负责会话绑定、路由编排、控制面查询、execution 恢复和响应聚合。
- `observability` 负责指标和 tracing，不放业务编排分支。
- `support` 负责 execution graph 还原、Dashboard 聚合、控制面视图 DTO 装配。

## 生产化约束

1. `sessionId` 必须全链路传递，店铺优先从 `X-Store-Id` 绑定，缺失时回退 `STORE_001`。
2. RAG 业务知识通过 classpath 文件维护，不在代码中硬编码业务知识。
3. 多步推理必须基于 `AbstractReActEngine` 扩展实现。
4. 工具层通过 `WorkOrderBackendGateway` 访问工单后端，禁止在工具中直接写数据访问。
5. 会话存储通过 `session.store.type` 切换 `memory` 或 `redis`。
6. 微服务主线至少维护网关层单元测试；路由、会话、RAG 加载逻辑的改动必须补测试。
7. `POST /api/control/plan-preview` 只做编排预览，不允许真实执行 Agent。
8. `Execution Runtime` 统一由 Gateway 产出事件、`dish-memory` 持久化。
9. 所有微服务暴露健康检查与监控端点，观测启动资源统一维护在 `ops/observability/`。
