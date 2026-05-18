# Phase 5 Test Plan: 全链路可观测与 Trace Bridge

> 历史重建说明：本测试计划基于 observability 代码、静态 dashboard、starter 资源与现存测试反推。它验证的是“观测底座和 trace bridge 已经成立”，不是远期完整质量评测平台。

## 测试目标

验证 Phase 5 在四个方面成立：

1. execution lifecycle 与审批等关键指标被稳定采集
2. traceId 规范贯穿 HTTP / Dubbo / 日志 / span
3. Mission Control 与 Grafana / Tempo 之间有可用的 trace bridge
4. 本地 observability starter 能支撑演示和排障

## 测试范围

### 单元测试

- `ExecutionMetricsService` 的计数器、计时器与 gauge 行为

### 配置与资源验证

- `TraceIdFilter` 与应用配置中的 trace header 约定
- `ops/observability` 启动资源是否齐备
- Dashboard JSON 是否包含核心变量与 bridge 面板

### 回归重点

- execution started / outcome / approval decisions / stream subscribers 等关键指标名称稳定
- Gateway 关键 span 名称与 trace 透传约定稳定
- 控制台页面中的 Trace Bridge 语义不应失效

## 关键场景

1. execution lifecycle 完成一次后，关键 metrics 被记录
2. 打开控制台可看到 Mission Control / Trace Bridge 入口
3. 本地启动 observability stack 后，Grafana 与 Tempo 地址可用
4. traceId 在文档、配置和代码中保持一致命名

## 现有测试锚点

- `dish-gateway/src/test/java/com/example/dish/gateway/observability/ExecutionMetricsServiceTest.java`
- `ops/observability/README.md`
- `ops/observability/grafana/dashboards/dish-agent-mission-control.json`
- `dish-gateway/src/main/resources/static/control-dashboard.html`

## 最小验证方式

```bash
# 单元测试
mvn test -pl dish-gateway -am -s settings-test.xml -DfailIfNoTests=false

# 本地观测资源
cd ops/observability
docker compose up -d
```

## 风险点与已知缺口

1. Phase 5 建立的是观测底座，不是完整离线/在线评测平台
2. 如果后续调整指标名、span 名或 dashboard variables，必须同步更新 starter 资源与文档，否则 trace bridge 会先漂
