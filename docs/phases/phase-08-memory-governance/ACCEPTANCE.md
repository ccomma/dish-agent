# Phase 8 验收记录

## 退出标准清单

- [x] tenant + subject 跨 session 复用且跨 tenant 隔离
- [x] 无 subject 保持 session-only
- [x] profile 白名单、版本冲突、TTL 和来源合同有效
- [x] summary 仅含结构化字段，版本/TTL/索引和失败降级有效
- [x] 删除 profile 与 summary 幂等且不误删其他数据
- [x] profile 依赖失败不阻断聊天
- [x] 相关测试、回归和编译通过
- [x] 文档、分支和剩余风险完整；提交/合并证据在对应动作后补齐

## 实际运行命令

```bash
mvn test -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
git diff --check
```

## 实际结果

- 2026-08-01：10 个主线模块测试通过；`dish-memory` 73 个测试零失败，新增 user-memory service、summary 上限与 Gateway 降级测试通过。
- 2026-08-01：10 个主线模块编译 `BUILD SUCCESS`，`git diff --check` 通过。
- 仓库全量 `mvn test` 仍会在 `langchain4j-enterprise` 因测试构造器依赖 `config.properties`/外部模型 HTTP 而失败；不属于正式微服务主线，未伪造外部服务结果。

后续基线更新：2026-08-04 在 `main` 合并代码审查加固后，`mvn test -s settings-test.xml` 的 12 个 reactor 模块全部 `BUILD SUCCESS`；上述全量测试失败已修复，不再是当前风险。

## 最终制品

- Phase 8 PRD、技术设计、测试计划、ADR-009、实现计划
- `dish-control-api` 用户记忆合同、`dish-memory` profile/summary 服务与存储适配
- Gateway subject header、profile CRUD、上下文装配和非阻断 summary writer
- subject 隔离、版本、白名单、删除、不可变性和降级测试

## 提交 / 分支证据

- 分支：`ccomma/phase-08-memory-governance`
- 规划提交：`5ccac05`
- 实现与验收提交：`d767260`
- main 合并提交：`3fb9a00`

## 剩余风险

- 真实 IAM header 防伪、Redis ACL/TLS 与集群一致性需部署验证。
- Redis 多实例原子 CAS 尚未在真实集群验证；当前单实例合同会明确返回版本冲突。
- 阶段验收时存在的 `langchain4j-enterprise` 离线测试问题已在后续基线消除；真实外部模型调用仍需显式配置并单独验证。
- 自动偏好抽取和推荐属于后续能力。
