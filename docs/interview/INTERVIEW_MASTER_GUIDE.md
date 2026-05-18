# dish-agent 面试总览指南

这份文档是 `dish-agent` 面试材料的总入口。  
它的目标不是替代正式真相层，而是帮你用一条清晰路径，把：

- 项目全貌
- 阶段演化
- 黄金业务场景
- 技术亮点
- 面试讲述模板

组织成可快速复盘、可高效讲述的整体。

正式技术真相仍以这些文档为准：

- [README.md](../../README.md)
- [DESIGN.md](../../DESIGN.md)
- [docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md](../roadmap/PROJECT_DEVELOPMENT_PLAN.md)
- `docs/prd/`
- `docs/technical/`
- `docs/testing/`

如果你现在最需要的是“先把项目看懂，再进入表达和模拟”，建议把这份文档和下面三份训练资产配合使用：

- [INTERVIEW_PROJECT_COGNITION_CARD.md](INTERVIEW_PROJECT_COGNITION_CARD.md)
- [INTERVIEW_DUAL_ROLE_FRAMING.md](INTERVIEW_DUAL_ROLE_FRAMING.md)
- [INTERVIEW_QUESTION_BANK.md](INTERVIEW_QUESTION_BANK.md)

## 一句话先定义项目

`dish-agent` 是一个面向餐饮 SaaS 的企业级 AI Agent 平台，它的核心不是聊天，而是把菜品问答、订单查询、退款处理、库存与政策查询这些真实业务请求，接入一套可规划、可治理、可观测、可回放的执行链路。

## 如何学习这个项目

### 15 分钟：建立全貌

按这个顺序读：

1. [README.md](../../README.md)
2. [INTERVIEW_PROJECT_COGNITION_CARD.md](INTERVIEW_PROJECT_COGNITION_CARD.md)
3. [DESIGN.md](../../DESIGN.md)
4. [docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md](../roadmap/PROJECT_DEVELOPMENT_PLAN.md)

目标：

- 先知道项目是什么
- 解决什么业务问题
- 为什么会长成 `Gateway -> Control Plane -> dish-memory -> runtime -> observability` 这条主线

### 1 小时：理解阶段演化

按这个顺序读：

1. `docs/prd/phase-01` 到 `phase-05`
2. [docs/technical/README.md](../technical/README.md)
3. 规范化 historical technical design
4. 对应 `docs/testing/phase-01` 到 `phase-05`

目标：

- 知道每个阶段到底解决了什么问题
- 知道哪些能力是当时真正交付了的
- 知道哪些旧文档里的内容其实只是未来设想

### 半天：建立面试叙事

按这个顺序读：

1. [INTERVIEW_STRATEGY.md](INTERVIEW_STRATEGY.md)
2. [INTERVIEW_PHASE_PLAN.md](INTERVIEW_PHASE_PLAN.md)
3. [INTERVIEW_DUAL_ROLE_FRAMING.md](INTERVIEW_DUAL_ROLE_FRAMING.md)
4. [INTERVIEW_GUIDE.md](INTERVIEW_GUIDE.md)
5. [INTERVIEW_QUESTION_BANK.md](INTERVIEW_QUESTION_BANK.md)
6. [INTERVIEW_EXTENSIONS.md](INTERVIEW_EXTENSIONS.md)

目标：

- 知道未来 1 个月最该继续做什么
- 知道哪些方向最能提高面试说服力
- 知道不同技术点各自解决了什么业务问题

## 推荐训练顺序

如果你现在的目标是“先深度复盘，再准备双岗位面试”，建议按下面三段走：

### Stage A：项目全貌复盘

1. [INTERVIEW_PROJECT_COGNITION_CARD.md](INTERVIEW_PROJECT_COGNITION_CARD.md)
2. 本文档
3. `README -> DESIGN -> roadmap -> Phase 1-5 历史文档 -> 当前 Phase 6 文档`

目标：

- 建立稳定的项目认知图
- 分清已完成事实与未来方向
- 固定三条黄金业务链路

### Stage B：双岗位讲法重组

1. [INTERVIEW_DUAL_ROLE_FRAMING.md](INTERVIEW_DUAL_ROLE_FRAMING.md)
2. [INTERVIEW_GUIDE.md](INTERVIEW_GUIDE.md)

目标：

- 把同一套事实分别讲成 AI / Agent 语境与 Java 后端 / 架构语境
- 不改变事实，只改变讲述重心

### Stage C：问答准备与模拟前热身

1. [INTERVIEW_QUESTION_BANK.md](INTERVIEW_QUESTION_BANK.md)
2. [INTERVIEW_EXTENSIONS.md](INTERVIEW_EXTENSIONS.md)

目标：

- 准备高频追问的答题路线
- 识别哪些话题可以讲深，哪些只适合作为未来方向

## 如何讲这个项目

最稳的讲法不是“我做了很多模块”，而是：

1. **先讲业务问题**
2. **再讲为什么普通 chatbot / 单体 Agent 不够**
3. **再讲平台是如何一步步演化出来的**
4. **最后讲现在最强的 2-3 条业务链路**

## 推荐讲解路径

### 第一步：用业务问题开场

推荐开场：

> 餐饮 SaaS 里的 AI 不只是回答菜品问题，它还会碰到订单、退款、库存、政策这些真实业务动作。问题在于，这些动作风险等级不同、知识结构不同、执行证据要求也不同，所以我没有把它做成一个单体聊天机器人，而是做成了一个可规划、可治理、可回放的多 Agent 平台。

### 第二步：讲清为什么系统要分层

推荐主线：

- Phase 1：先把业务请求稳定接进主链
- Phase 2：再把规划、策略、审批抽成控制面
- Phase 3：把记忆和知识检索统一进 `dish-memory`
- Phase 4：把执行过程变成 persisted runtime
- Phase 5：把 metrics、trace、Mission Control 做出来

这一段的目标不是背阶段号，而是让面试官理解：

> 这套结构不是预设出来的，而是被真实业务和治理问题一步步逼出来的。

### 第三步：落到三条黄金业务链路

最推荐的三条主线：

1. **退款审批链**
   - 体现 policy / approval / replay / trace
2. **菜品 / 政策问答链**
   - 体现 `dish-memory`、RAG 2.0、分类型知识检索
3. **运行态排障与回放链**
   - 体现 execution runtime、Mission Control、Trace Bridge

这三条链路组合起来，能同时证明：

- 你理解真实业务问题
- 你理解 AI 系统为什么需要治理和证据链
- 你不仅会做 demo，还会考虑 production 运维

## 讲述模板

### 30 秒版本

> `dish-agent` 是一个面向餐饮 SaaS 的企业级 AI Agent 平台。我不是把它做成一个会聊天的机器人，而是让自然语言请求进入一条真实业务执行链：请求会先经过 Gateway 路由，再进入 Planner / Policy / Memory 这些控制能力，最后由不同 Agent 执行，并保留审批、运行态回放和 trace 证据。这样它既能做菜品问答，也能支撑退款审批、订单查询和后续运维排障。

### 2-3 分钟版本

> 我这个项目的出发点是，餐饮 SaaS 里的 AI 问题其实不是“模型会不会说话”，而是它能不能安全地接入真实业务系统。  
> 所以我没有做单体 chatbot，而是先在 Phase 1 做了 Gateway + Agent Cluster，把菜品问答、工单动作和闲聊分开。  
> 接着在 Phase 2 把 Planner、Policy、Approval 抽成控制面，因为退款、库存这类高风险动作不能只靠模型自己决定。  
> 然后在 Phase 3 把记忆和基础检索统一进 `dish-memory`，让执行链和知识检索有共同底座。  
> Phase 4 再把执行过程做成 persisted runtime 和 replay，这样审批通过后可以继续执行，出了问题也能回放。  
> Phase 5 则把 metrics、trace、Mission Control 和 Grafana bridge 打通，让平台具备可观测性。  
> 现在我正在推进 Phase 6，把单路检索升级成更适合餐饮知识结构的多路召回和重排底座。  
> 这套项目最能体现我能力的地方，不是用了多少 AI 名词，而是我试图把 AI 放进真实餐饮业务里，同时保住治理边界、证据链和生产可运维性。

### 退款审批链模板

> 退款不是普通问答。它涉及金额、规则、权限和风控，所以我的设计是：用户请求先进入 Gateway，Planner 把它编成执行步骤，Policy 判断是否需要审批，如果需要就创建审批票据并挂起。之后审批通过，Execution Runtime 会基于 persisted graph 恢复执行；审批拒绝，也会留下完整 trace 和 runtime 证据。这条链体现的核心不是“Agent 会不会做退款”，而是“高风险业务动作如何被治理”。

### 菜品 / 政策问答链模板

> 菜品、过敏原、活动规则、退款政策这些知识结构完全不一样，所以我没有把检索做成 generic RAG。现在项目里 `dish-memory` 已经统一了基础记忆和检索入口，Phase 6 正在把它升级成更适合餐饮场景的多路召回、重排和分类型 chunk 策略。这个点能证明我不只是会接一个向量库，而是真的理解业务知识结构会反向决定检索系统设计。

### Runtime / Replay / 排障链模板

> 很多 AI 项目只展示“答得出来”，但上线之后最难的是“答错了怎么办”。我这里专门补了 Execution Runtime、event replay、Mission Control 和 Trace Bridge。这样当一次执行失败时，我可以判断问题是路由、策略、检索还是工具调用出了错。这条链很重要，因为它说明我理解的是 production AI 系统，而不是一次性的 demo。

## 常见追问时该怎么接

### “为什么不直接做一个单体 Agent？”

答法要点：

- 风险动作与低风险问答不能混做
- 规划、策略、执行、记忆和观测需要独立升级
- 单体 Agent 很难解释“这次失败到底是哪一层出问题”

正式依据：

- [DESIGN.md](../../DESIGN.md)
- [docs/roadmap/PROJECT_DEVELOPMENT_PLAN.md](../roadmap/PROJECT_DEVELOPMENT_PLAN.md)

### “为什么这个项目能体现 AI / Agent 能力，而不只是 Java 微服务能力？”

答法要点：

- 检索、策略、审批、runtime、trace 都是围绕 Agent 系统建设的
- 不只是普通 CRUD 微服务
- 重点是把自然语言请求接进真实业务执行链，同时保住治理和证据

正式依据：

- [DESIGN.md](../../DESIGN.md)
- Phase 3 / 4 / 5 的 historical docs

### “你现在最值得继续做什么？”

答法要点：

- 优先做 Phase 6 RAG 2.0
- 优先做退款审批链和菜品 / 政策问答链的真实证据
- 不急着把所有未来方向一次性铺开

辅助依据：

- [INTERVIEW_STRATEGY.md](INTERVIEW_STRATEGY.md)
- [INTERVIEW_PHASE_PLAN.md](INTERVIEW_PHASE_PLAN.md)

## 这份文档和其他 interview 文档怎么配合

- [INTERVIEW_STRATEGY.md](INTERVIEW_STRATEGY.md)
  - 回答“未来 1 个月该怎么收敛项目”
- [INTERVIEW_PROJECT_COGNITION_CARD.md](INTERVIEW_PROJECT_COGNITION_CARD.md)
  - 回答“如果只给我一页，我该怎么抓住项目全貌”
- [INTERVIEW_DUAL_ROLE_FRAMING.md](INTERVIEW_DUAL_ROLE_FRAMING.md)
  - 回答“同一个项目，AI 岗和后端岗分别该怎么讲”
- [INTERVIEW_PHASE_PLAN.md](INTERVIEW_PHASE_PLAN.md)
  - 回答“先做什么、后做什么，性价比如何”
- [INTERVIEW_GUIDE.md](INTERVIEW_GUIDE.md)
  - 回答“每条业务链路和技术点怎么讲”
- [INTERVIEW_QUESTION_BANK.md](INTERVIEW_QUESTION_BANK.md)
  - 回答“高频追问怎么答、该引用哪些正式文档和代码锚点”
- [INTERVIEW_EXTENSIONS.md](INTERVIEW_EXTENSIONS.md)
  - 回答“如果时间足够，还能往哪些方向扩”

如果你只想快速复盘并准备面试，优先读这份总览指南；如果你想深入某个问题，再跳到对应文档或正式真相层继续看。
