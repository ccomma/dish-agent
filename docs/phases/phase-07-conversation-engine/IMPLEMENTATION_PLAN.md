# Phase 7 实现计划：智能对话引擎

## 执行目标

在 Gateway 主链增加可测试、可降级的会话上下文解析与澄清门，并把每轮结果写入 `dish-memory`，保证不完整高风险请求不会进入业务执行。

## 前置条件

- Phase 6 已合并到 `main`，`MemoryTimelineService` 和 `MemoryWriteService` 可用。
- Phase 7 PRD、技术设计与测试计划已经建立并保持一致。
- 从干净 `main` 创建 `phase-07-conversation-engine` 分支和独立 worktree。

## M1：对话状态与确定性澄清

- [ ] 为 Gateway 响应增加向后兼容的 conversation state、missing slots、context resolved 与 resolved slots 字段。
- [ ] 新建 `ClarificationDecision` 与 `ConversationClarificationPolicy`。
- [ ] 先写库存、订单、退款缺失槽位测试，再实现最小规则。
- [ ] 验证开放式菜品问题和完整请求不被误拦截。

检查点：
```bash
mvn test -pl dish-gateway -am -s settings-test.xml -DfailIfNoTests=false
```

## M2：同 session 上下文解析

- [ ] 新建 `ConversationContextResolver`，通过 `MemoryTimelineService` 查询最近 `dialogue_turn`。
- [ ] 先写最近值补全、本轮优先、tenant/session 请求边界、空历史和 RPC 异常测试。
- [ ] 返回新的 `RoutingDecision` 与新的 `AgentContext`，不原地覆盖本轮显式槽位。
- [ ] 把解析步骤接到 routing 之后、planning 之前。

检查点：
```bash
mvn test -pl dish-gateway -am -s settings-test.xml -DfailIfNoTests=false
```

## M3：澄清短路与轮次持久化

- [ ] 新建 `ConversationTurnWriter`，通过 `MemoryWriteService` 写 `SHORT_TERM_SESSION/dialogue_turn`。
- [ ] 先写合同字段、内容截断、false/exception 降级测试。
- [ ] 在 `ChatExecutionServiceImpl` 中对澄清请求返回结构化响应，确保不调用 planner、policy、event publisher 或 Agent。
- [ ] 对正常、失败、审批、阻断和澄清结果统一记录轮次。
- [ ] 新建 `ConversationMetricsService`，记录 conversation state 与 context outcome 的低基数指标。
- [ ] 为主链增加上下文补全继续执行与澄清零执行测试。

检查点：
```bash
mvn test -pl dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
```

## M4：memory 合同回归、文档与验收

- [ ] 补充 `dialogue_turn` 时间线 tenant/session 隔离与倒序读取集成测试。
- [ ] 更新配置示例、README、DESIGN、roadmap、技术索引与 Phase 7 handoff。
- [ ] 运行 Gateway + memory 定向测试、Phase 6 跨模块回归和主链编译。
- [ ] 将真实命令、结果、制品、提交与剩余部署风险写入 ACCEPTANCE。
- [ ] 完成工程基线检查和最终 diff 审计。

检查点：
```bash
mvn test -pl dish-agent-dish,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
git diff --check
```

## 协调与顺序说明

- M1 先固定安全规则，M2 才接入历史补全，避免解析器同时承担是否执行的职责。
- M3 只在 Gateway 编排层短路，不能把澄清判断下放给业务 Agent。
- 每个实现切片遵循先失败测试、再最小实现、再相关回归。
- 真实 Redis/LLM 环境验证只记录为部署项，不伪造本地结果。

## 完成标准

- PRD 全部验收标准有自动化证据或明确部署环境项。
- Phase 7 相关测试通过，Phase 6 检索主链无回归，主微服务链编译成功。
- ACCEPTANCE、CURRENT_HANDOFF、roadmap 和 README 反映真实阶段状态。
- Phase 分支已提交并推送，随后按开发流程合并到 `main` 并保留阶段分支。
