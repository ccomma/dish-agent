# dish-agent Docs

`docs/` 是共享项目上下文命名空间，不属于某一个 agent、skill、自动化流程或工具。

## 真相归属

| 文档/目录 | 负责内容 | 不负责内容 |
| --- | --- | --- |
| `../README.md` | 项目入口、快速开始、阅读路径 | 当前 phase 状态、长设计记忆、执行态恢复 |
| `../DESIGN.md` | 长期产品判断、原则、非目标、稳定架构边界 | 当前阶段状态、分支步骤、文档加载策略 |
| `context/` | 当前执行态、恢复入口、验证命令、下一步 | 长设计历史、完整 phase 设计 |
| `process/` | 正式 phase execution workflow、上下文加载协议、阶段更新规则 | 当前 phase 状态、产品定位 |
| `roadmap/` | phase 顺序、目标、输入、输出、验收标准、退出条件、前置依赖 | 实现任务拆分、代码细节 |
| `phases/` | phase handoff、implementation plan、acceptance evidence | 长期产品方向 |
| `prd/` | 为什么做、给谁做、成功标准、非目标、需求边界 | 模块实现细节、当前任务状态 |
| `technical/` | 当前 phase 的技术契约、规范化历史阶段技术设计，以及按需读取的历史/辅助架构说明 | 产品定位、日常进度、默认执行态恢复 |
| `testing/` | 测试策略、fixture、回归风险、验证命令 | acceptance 事后证据 |
| `adr/` | 难逆转、跨阶段、需要背景的持久决策 | 临时想法、常规实现取舍 |
| `discovery/` | 上游探索输入与已消费归档 | 当前执行态、正式 phase 需求或技术契约 |
| `interview/` | 面试展示策略、项目讲解和求职导向补充材料 | 当前正式真相层 |
| `openapi/` | 接口契约资产 | 产品定位、phase 规划、执行态 |
| `templates/` | 项目内可复用文档骨架 | 当前项目状态、真实证据 |

## 跨阶段技术辅助文档

像 [PERFORMANCE_OPTIMIZATION.md](PERFORMANCE_OPTIMIZATION.md) 这类跨阶段技术策略文档，默认视为辅助层：

- 可以为多个 phase 的技术设计提供输入
- 不直接拥有某个 phase 的技术契约
- 不替代 `docs/technical/` 下的阶段技术设计
- 只有当当前任务显式涉及性能、缓存、容量或延迟预算时，才按需读取

`technical/` 目录内部也存在“当前正式 technical design”与“历史/辅助技术参考”的区分，进入实现前先读取 [technical/README.md](technical/README.md) 判断当前应以哪份文档为正式技术契约。

## 写入规则

写入前先判断责任归属。如果某个主题已经有 owning layer，就更新或引用那个 layer，而不是复制一份到别处重新定义。

## 辅助层规则

`discovery/`、`interview/`、`openapi/` 等目录允许存在，但默认不进入主加载链。只有当当前任务显式需要它们，或 owning layer 指向它们时，才按需读取。

## 历史记录规则

历史 phase 文档默认是证据记录。除非历史记录会误导当前工作，否则不要只为了套用新的文档规范而重写它们。

当前仓库里的 Phase 1-5 `PRD / Test Plan` 属于**历史重建型阶段文档**：它们基于代码、测试、ADR 和仍然可验证的实现事实反推整理，目的是帮助阅读者理解系统演化，而不是冒充当年逐日维护的执行态记录。

`technical/` 目录中也存在两层历史材料：

- 规范化 historical technical design：负责表达“该 phase 当时真正交付了什么”
- 旧 `*-architecture.md`：保留背景说明、长期设想和辅助参考价值，不再作为正式 technical truth

这两层都不是当前 phase 的正式技术契约，但前者比后者更适合拿来系统理解项目演化。
