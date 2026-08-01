# Phase 9 测试计划

重点验证 tenant 泄漏、环路/路径爆炸、Cypher 注入、非法资产 URI、图存储故障拖垮检索。

- node/edge/asset 白名单、版本和不可变性。
- 1/2/3 hop 路径、环路、limit、关系过滤、孤立节点。
- tenant 隔离、幂等删除、缺失端点拒绝。
- Neo4j 参数化请求包含 tenant 条件，不拼接用户值。
- graph channel unavailable 时 canonical retrieval 保持结果。

```bash
mvn test -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
git diff --check
```
