# Phase 10 测试计划

- 灰度 0/100%、稳定桶、tenant 隔离、冻结与回滚。
- 工具状态、风险、owner、Agent allowlist。
- 评测成功率、意图准确率、p95、空样本、重复 run 和跨 tenant。
- Redis key/codec 合同、依赖失败、HTTP 参数校验。
- 10 主线模块回归与编译。

```bash
mvn test -pl dish-common,dish-control-api,dish-memory,dish-gateway -am -s settings-test.xml -DfailIfNoTests=false
mvn test -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml -DfailIfNoTests=false
mvn compile -pl dish-common,dish-control-api,dish-memory,dish-planner,dish-policy,dish-gateway,dish-agent-dish,dish-agent-workorder,dish-agent-chat -am -s settings-test.xml
```
