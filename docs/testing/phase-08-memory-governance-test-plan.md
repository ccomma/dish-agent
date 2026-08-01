# Phase 8 测试计划：用户级记忆与生命周期治理

## 验证目标与范围

证明跨 session 复用只发生在同 tenant + subject，显式 profile 与结构化 session summary 可独立版本化、过期和幂等删除，同时无身份或依赖失败不会破坏既有聊天与治理主链。

## 关键风险

1. 相同 subjectId 跨 tenant 泄漏。
2. 缺少 subjectId 时退化为 store 共享画像。
3. 并发更新静默覆盖。
4. 删除误伤 session/approval/long-term 数据。
5. 自由字段绕过白名单或造成超大 payload。
6. profile RPC 失败阻断聊天。
7. summary 混入原始对话或交易敏感字段，或失败反向阻断主链。

## 分层测试策略

- 单元：identity validator、preference policy、codec、version merge、AgentContext copy。
- storage：in-memory/Redis profile、summary/index key、TTL 刷新、隔离、删除、过期。
- service：profile 与 summary 的 get/upsert/delete 参数、版本和冲突结果。
- Gateway：header/CRUD、聊天 profile 装配、有效结果 summary 更新与降级。
- 回归：Gateway + memory、dish-agent-dish、10 模块编译。

## 关键场景

| 场景 | 预期 |
| --- | --- |
| STORE-A/U1 在 S1 写偏好，S2 读取 | 命中同版本偏好 |
| STORE-B/U1 读取 | 空，不跨 tenant |
| 无 subject 聊天 | 不调用用户记忆服务 |
| expectedVersion 落后 | conflict，不覆盖 |
| 非白名单或超长值 | 拒绝 |
| 重复删除 U1 | 两次均成功，读取为空 |
| profile RPC 异常 | 聊天继续且 outcome=unavailable |
| 有 subject 的有效对话结果 | 只更新意图、状态、轮次和 trace 等结构化 summary |
| 无 subject/失败对话/summary RPC 异常 | 不沉淀或非阻断，不改变对话结果 |
| summary 输入包含原始文本字段 | 合同不存在该字段，无法持久化 |
| 删除 U1 后查 U2/session approval | 数据仍在 |

## Fixture 与环境

- 单元与 service 测试使用可注入时钟/in-memory storage。
- Redis 合同使用 recording template 验证 key、TTL 与 delete，不伪造真实集群结果。
- 真实 IAM、Redis ACL/TLS、多实例原子 CAS 作为部署项；当前自动化只证明服务合同与 key/TTL 适配可接入。

## 验证命令

```bash
mvn test -pl dish-common,dish-control-api,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn test -pl dish-agent-dish,dish-gateway,dish-memory -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
git diff --check
```

## 验收映射

- PRD 1/2：identity、tenant/subject isolation、无身份路径。
- PRD 3/4：显式优先、version/source tests。
- PRD 4：summary 结构、写入时机、失败降级和独立版本。
- PRD 5：profile + summary delete isolation/idempotency。
- PRD 6/7：Redis contract 与 Gateway degradation。

## 已知延后项

- 真实上游 IAM 防伪和授权策略。
- 真实 Redis 集群并发、备份和清理延迟。
- 推荐排序和自动偏好抽取。
