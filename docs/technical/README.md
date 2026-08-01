# technical Docs

`technical/` 目录用于存放正式技术设计和历史/辅助架构说明，但两者的真相级别不同，不能混读。

## 当前正式技术契约

以下文档属于当前或最近一次正式 phase planning 产出的 `technical-design`，默认可作为实现前的正式技术契约读取：

- [phase-10-platform-evaluation-technical-design.md](phase-10-platform-evaluation-technical-design.md)：最近完成阶段的 release、tool catalog 与 evaluation 契约
- [phase-09-multimodal-knowledge-graph-technical-design.md](phase-09-multimodal-knowledge-graph-technical-design.md)：最近完成阶段的图谱、多跳遍历与资产元数据契约
- [phase-08-memory-governance-technical-design.md](phase-08-memory-governance-technical-design.md)：最近完成阶段的用户身份、偏好投影与生命周期契约
- [phase-07-conversation-engine-technical-design.md](phase-07-conversation-engine-technical-design.md)：最近完成阶段的对话上下文与澄清技术契约
- [phase-06-rag-technical-design.md](phase-06-rag-technical-design.md)：最近完成阶段的 RAG 2.0 技术契约
- [elasticsearch-long-term-index-contract.md](elasticsearch-long-term-index-contract.md)：Phase 6 ES 物理索引、mapping、template、alias、bootstrap 与迁移的执行合同

这些文档负责：

- 当前 phase 的模块边界、接口、模型、存储与失败模式
- 与 PRD、测试计划对齐后的实现前技术约束

这些文档不负责：

- 长期产品定位
- 当前执行态恢复
- 历史 phase 的事实记录

## 规范化历史阶段技术设计

以下文档是基于代码、测试、ADR 和现存技术资料反推整理出来的 **historical technical design**。它们的目标是帮助阅读者理解“当时真正交付了什么”，而不是替代当前 phase 的正式技术契约：

- [phase-01-microservice-agent-mainline-technical-design.md](phase-01-microservice-agent-mainline-technical-design.md)
- [phase-02-control-plane-approval-technical-design.md](phase-02-control-plane-approval-technical-design.md)
- [phase-03-memory-retrieval-foundation-technical-design.md](phase-03-memory-retrieval-foundation-technical-design.md)
- [phase-04-execution-runtime-technical-design.md](phase-04-execution-runtime-technical-design.md)
- [phase-05-observability-trace-bridge-technical-design.md](phase-05-observability-trace-bridge-technical-design.md)

这些文档负责：

- 历史阶段的规范化技术事实重建
- 已完成模块边界、接口契约、失败模式和 tradeoff 的整理
- 为阅读者提供“不先看代码也能理解系统演化”的正式技术入口

这些文档不负责：

- 当前 phase 的实现前技术约束
- 未来愿景的推进顺序
- 当前执行态恢复

## 历史与辅助参考

以下文档默认视为历史架构说明或跨阶段技术参考，不再作为正式 historical technical truth 的主入口：

- [phase-01-agent-architecture.md](phase-01-agent-architecture.md)
- [phase-02-safety-policy-architecture.md](phase-02-safety-policy-architecture.md)
- [phase-03-memory-architecture.md](phase-03-memory-architecture.md)
- [phase-05-observability-architecture.md](phase-05-observability-architecture.md)

这些文档可以提供：

- 早期架构背景
- 长期技术设想
- 跨阶段实现参考

但它们不应默认决定：

- 当前 phase 的实现边界
- 当前主加载链中的技术真相
- 历史阶段“已经交付了什么”的最终表述

## 读取规则

1. 进入正式实现前，优先读取当前 phase 对应的 `*-technical-design.md`。
2. 想系统理解项目演化时，优先读取规范化历史阶段技术设计，再按需补充旧的历史/辅助架构说明。
3. 只有当当前设计明确需要历史背景、长期演进原因或跨阶段参考时，才按需读取历史与辅助参考文档。
4. 如果历史参考中的内容重新成为当前 phase 的正式约束，应把 owning content 写回当前 technical design、ADR 或其他正式 planning layer，而不是继续把旧文档当隐藏真相层。

## 命名约定

- 正式 technical truth 统一使用 `phase-XX-<slug>-technical-design.md`。
- `*-architecture.md` 默认只承担背景说明、长期设想和历史辅助参考，不进入主工作流引用链。
- 如果某份 `architecture` 文档里的内容仍被当作正式真相使用，说明它还没有完成拆分或规范化，属于待治理状态。
