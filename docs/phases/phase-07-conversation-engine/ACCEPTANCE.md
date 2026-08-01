# Phase 7 验收记录

## 退出标准清单

- [x] 同 store、同 session 最近轮次可补全缺失业务槽位
- [x] 本轮显式值优先于历史值
- [x] 缺关键槽位时返回结构化澄清且不进入执行链
- [x] memory 读取失败时不猜测，写入失败时不覆盖业务响应
- [x] 对话轮次写入短期记忆并保持 tenant/session 隔离
- [x] 新增响应字段保持既有调用兼容
- [x] 相关测试、跨模块回归和主链编译通过
- [x] 文档、提交、分支和剩余风险记录完整

## 实际运行命令

2026-08-01 执行：

```bash
mvn test -pl dish-agent-dish,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
mvn test -s settings-test.xml -DfailIfNoTests=false
git diff --check
```

## 实际结果

- 阶段回归成功：`dish-gateway` 47 tests、`dish-agent-dish` 5 tests、`dish-memory` 67 tests，均为 0 failure / 0 error。
- 主微服务链 10 个 reactor 模块编译成功。
- `ConversationContextResolverTest` 先证明退款意图会错误继承菜品槽位，再实现按意图域恢复后 5 tests 全部通过。
- `MemoryReadWriteServiceImplTest` 18 tests 通过，覆盖 `dialogue_turn` tenant/session 隔离与 newest-first。
- 仓库全量测试运行到历史示例模块 `langchain4j-enterprise` 时失败：137 tests 中 22 errors，均由缺少本地 `config.properties` 引起；在此之前的核心模块全部成功。该问题不由 Phase 7 引入，也不作为核心微服务阶段验收的伪通过项。
- `git diff --check` 无 whitespace error。

## 关闭后拷打与修复

2026-08-01 使用 `product-validate` 反向检查时发现：设计声称对话轮次沿用会话 TTL，但 Redis 实现把 `dialogue_turn` 写入无 TTL 的通用 ZSET，存在永久保留和陈旧槽位复用风险。

修复结论：

- 生命周期 owner 保持为 `dish-memory`，不把 Redis 策略泄漏给 Gateway。
- `dialogue_turn` 改写到 `dish:memory:{tenantId}:session:{sessionId}:dialogue-turns` 专用 ZSET。
- 每次写入设置/刷新 `MEMORY_DIALOGUE_TURN_TTL`，默认 `12h` 且必须为正数。
- 精确的同 session `dialogue_turn` 查询路由到专用键；审批和其他记录继续使用通用时间线，不继承对话 TTL。
- 新增 Redis 存储合同测试，分别覆盖专用写入与 TTL、专用读取、审批不受影响。
- 修复后验证：`dish-gateway` 47 tests、`dish-memory` 70 tests，均为 0 failure / 0 error；10 模块主微服务链编译成功，`git diff --check` 通过。

## 最终制品

- `docs/prd/phase-07-conversation-engine.md`
- `docs/technical/phase-07-conversation-engine-technical-design.md`
- `docs/testing/phase-07-conversation-engine-test-plan.md`
- `docs/phases/phase-07-conversation-engine/IMPLEMENTATION_PLAN.md`
- `dish-gateway/.../conversation/ConversationContextResolver.java`
- `dish-gateway/.../conversation/ConversationClarificationPolicy.java`
- `dish-gateway/.../conversation/ConversationTurnWriter.java`
- `dish-gateway/.../observability/ConversationMetricsService.java`
- `dish-gateway/.../service/impl/ChatExecutionServiceImpl.java`
- `dish-gateway/.../dto/GatewayResponse.java`
- 对应 Gateway 单元/主链测试与 `dish-memory` 时间线回归测试

## 提交 / 分支证据

- 规划基线提交：`9b2e12f`
- 实现分支：`phase-07-conversation-engine`
- 实现提交：`4d07f1d`
- 验收提交：`795b61a`
- 合并提交：`3deda34`
- `origin/phase-07-conversation-engine` 已保留为阶段证据；最终关闭文档随 `main` 收尾提交推送。

## 剩余风险

- 真实 Redis 多实例一致性与故障切换需部署环境验证。
- 真实 Nacos/Dubbo 跨进程超时、熔断和服务发现需部署环境验证。
- 真实 LLM 的口语化意图/参数抽取质量不属于确定性上下文层单元验收。
- 跨 session 用户偏好属于 Phase 8。
- 历史示例模块 `langchain4j-enterprise` 需要由其 owner 提供测试配置或改造为可注入配置；不影响主微服务链，但会使仓库根目录全量测试保持失败。
