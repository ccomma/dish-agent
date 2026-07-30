# Product Brief: dish-agent 面试展示版收敛

> 状态：已部分消费（仅表达层）
> 当前定位：上游探索输入
> 使用规则：用于把 `dish-agent` 从“技术上已经有深度的 Agent 平台”收敛成“更能通过餐饮 SaaS / AI Agent 面试”的高说服力展示样板。当前仅允许它影响 `docs/interview/`、`DESIGN.md` 与 roadmap 中的表达优先级；它不是当前执行态文档，也不直接替代 roadmap、phase PRD、技术设计或 handoff。

## Status

已部分消费（仅表达层）

## Evidence level

混合：

- **事实**：项目已具备 Gateway / Control Plane / Policy / Approval / 双层记忆 / Execution Runtime / Mission Control / Trace Bridge 等基础
- **假设**：在未来 1 个月内，如果把业务场景、检索证据和治理链路讲透，项目的面试说服力会显著提升

## Problem statement

当前 `dish-agent` 已经有较强的架构与治理能力，但还没有完全收敛成一个面向餐饮真实业务、业务问题清晰、技术取舍可解释、结果证据可展示的面试作品。结果是项目“技术很多”，但未必能在有限面试时间里稳定证明候选人在 AI Agent、RAG、治理和生产化方面的真实能力。

## Target users

- **Primary**：准备在 1 个月内通过 AI / Agent / 餐饮 SaaS 相关技术面试的项目维护者
- **Secondary**：在面试中评估候选人是否真正理解业务系统、AI 架构和生产治理的技术面试官

## Core value proposition

把 `dish-agent` 收敛成一个以真实餐饮业务问题为核心、能讲清楚“为什么这样设计、解决了什么问题、下一步最值得做什么”的高说服力展示样板，而不是继续扩散成大量平行技术支线。

## Key design decisions

1. 默认优先围绕两条黄金业务场景收敛：退款审批链、菜品 / 政策问答链
2. Phase 6 `RAG 2.0` 是未来 1 个月最自然也最值得做深的主线
3. `Execution Runtime`、Mission Control、Trace Bridge 不只是平台能力，也应成为面试展示资产
4. 面试导向内容主要沉淀在 `docs/interview/`，不把个人求职上下文写进核心产品真相层
5. 只有那些即使不考虑求职也成立的业务化表达，才回写到 `DESIGN.md` 或 roadmap

## 当前吸收状态

已被吸收的部分：

- roadmap 中“优先业务样板”的表达优先级
- `DESIGN.md` 中“业务闭环优先于 demo 漂亮”的表达方向
- `docs/interview/` 中的面试材料组织方式

尚未被吸收为当前 Phase 6 execution truth 的部分：

- 当前 phase 的 owner 判定
- 当前 phase 的技术契约
- 当前 phase 的 acceptance 证据要求
- 任何会改变 Phase 6 范围、契约或里程碑顺序的建议

## Boundaries

- **包含**
  - 面试展示策略
  - 面试导向阶段推进建议
  - 黄金业务场景与技术点映射
  - 对核心产品文档中业务表达和未来阶段优先级的适度强化

- **不包含**
  - 当前 Phase 6 的执行态切换
  - 直接重写当前 phase PRD、技术设计或 handoff
  - 把所有未来方向都提升成短期必须执行内容
  - 把 Agentic RAG、多模态、GraphRAG 等未来方向伪装成已完成能力
  - 把 owner / ingestion / evidence-path 的执行决策从正式 phase 文档手里拿走

## Success signals

- 能稳定用 2-3 条真实餐饮业务链路讲清项目价值
- 每条黄金场景都能映射到明确的技术设计和治理边界
- Phase 6 能提供至少一组真实的检索质量 / 延迟 / 降级证据
- 面试材料能清楚区分“已完成资产”“当前正在做”“未来方向”

## Constraints and assumptions

- 时间窗口只有约 1 个月
- 不应同时推进过多未来方向
- 项目必须继续落在真实餐饮 SaaS 场景中，而不是 generic AI demo
- 某些效果指标目前仍需通过后续实现和采样获得，不能伪造

## Validation questions

- 退款审批链和菜品 / 政策问答链，哪条更适合作为第一展示主线
- 在 1 个月窗口里，是优先把 Phase 6 做深，还是提前拉起一部分多轮对话 / 用户记忆能力
- 面试中最容易被追问的证据缺口，优先是检索质量、延迟、还是执行治理闭环

## Recommended next workflow

Phase 6 完成并产出真实检索证据后，再继续消费到 `docs/interview/` 与展示话术；在此之前保持为表达层输入，不继续上推到当前 phase 的正式 execution truth。
