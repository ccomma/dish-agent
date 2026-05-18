# PRD: Phase 5 — 全链路可观测与 Trace Bridge

> 历史重建说明：本文件根据当前 observability 代码、静态控制台、Grafana/Tempo 启动资源、测试和技术文档反推 Phase 5 的真实阶段目标。它强调的是“可观测底座落地”，不是远期完整质量平台。

## 为什么当时做

到 Phase 4 为止，系统已经拥有 execution runtime 和 replay，但“能回放”还不等于“好排障、好展示、好治理”：

- 没有统一指标就难以快速知道系统健康度
- 没有 trace 深链就难以从控制台跳到具体跨服务链路
- 没有 dashboard 就难以把平台能力转化为研发/面试都能看懂的资产

餐饮 Agent 平台真正要落地，不能只会执行，还要让人能看清执行质量、延迟、审批状态和链路瓶颈。

## 主要使用方

### 直接使用方

- Gateway 控制台 / Mission Control 使用者
- 需要排障、演示和观察执行链路的研发与运维人员

### 间接受益方

- 后续评测平台、灰度发布和质量治理能力

## 问题陈述

Phase 5 要解决：

1. 如何为 execution lifecycle、节点状态、审批、流订阅建立统一指标
2. 如何把 `traceId` 从 HTTP、Dubbo 到日志与 span 全链贯通
3. 如何把 Gateway 控制台和 Grafana / Tempo 打通，形成 trace bridge
4. 如何提供一套可本地启动、可演示的 observability starter

## 阶段目标

1. 建立 Micrometer 指标采集与关键 execution metrics
2. 建立 `X-Trace-Id` / Dubbo `traceId` / MDC 的统一透传约定
3. 为 Gateway 关键步骤补手工 span
4. 建立 Mission Control 与 Grafana/Tempo 的 drill-down / service graph 深链
5. 提供可复现的本地 observability 启动资源

## 范围外

- 离线评测集、RAGAS、大规模质量平台自动阻断
- 多租户质量对比与 Agent 生命周期平台
- 检索质量本身的 Phase 6 升级

## 成功标准

历史 Phase 5 的可验证退出结果包括：

- execution lifecycle 指标被采集
- Gateway 能记录关键 span
- `traceId` 贯穿 HTTP / Dubbo / 日志
- 控制台能跳转 Grafana 相关 trace / service graph 视图
- `ops/observability` 目录可启动 Prometheus / Grafana / Tempo / Collector

## 产品需求

### R1. 核心指标

- 系统必须采集 execution started / outcome / node transitions / node latency / approval decisions / stream subscribers 等核心指标

### R2. 全链路 trace 透传

- HTTP 入口统一使用 `X-Trace-Id`
- Dubbo attachment 统一使用 `traceId`
- 日志侧保留 `traceId` 关联能力

### R3. Mission Control 与 Trace Bridge

- 控制台不只显示 DAG 和事件，还应支持跳转到 Grafana / Tempo 视图
- Trace bridge 要让使用者能快速锁定：
  - executionId
  - traceId
  - target agent
  - focus service
  - nodeId

### R4. 本地演示能力

- observability stack 必须能被本地快速启动
- 便于研发排障和面试展示

## 代码与文档对齐证据

- `dish-gateway/src/main/java/com/example/dish/gateway/observability/ExecutionMetricsService.java`
- `dish-gateway/src/main/java/com/example/dish/gateway/config/TraceIdFilter.java`
- `dish-gateway/src/main/resources/static/control-dashboard.html`
- `ops/observability/README.md`
- `ops/observability/docker-compose.yml`
- `ops/observability/grafana/dashboards/dish-agent-mission-control.json`
- `docs/technical/phase-05-observability-trace-bridge-technical-design.md`

## 留给后续阶段的问题

- 平台已具备 observability 底座，但离线/在线评测体系仍不完整
- dashboard 能看健康和链路，但还没有与检索质量、模型质量强绑定的统一评估口径
