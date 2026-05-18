# Phase 5 Technical Design: 全链路可观测与 Trace Bridge

> 历史重建说明：本文件根据当前 `dish-gateway` observability 代码、控制台页面、Grafana/Tempo 资源、测试与历史说明反推而来。它只记录 Phase 5 已落地的观测底座，不把未来的完整评测平台、Agent 生命周期平台写成已完成事实。

## 设计目标与范围

Phase 5 的任务是把“已有 execution runtime 和 replay”提升为“可被观察、可被排障、可被演示”的平台能力。

本阶段负责建立：

- execution lifecycle metrics
- traceId 全链透传约定
- Gateway 关键步骤手工 span
- Mission Control 控制台与 Grafana / Tempo 的 trace bridge
- `ops/observability` 本地启动资源

本阶段不负责：

- 完整离线评测集与自动阻断平台
- 全量 LLM-as-Judge / RAGAS 平台化
- Agent 注册、灰度、退役的一整套生命周期平台
- 检索质量本身的升级

## 相关需求映射

Phase 5 主要服务这些需求：

1. 执行链需要核心指标，便于快速判断平台是否健康
2. 排障必须能从控制台顺着 traceId 深链到具体跨服务链路
3. 平台能力需要一套可本地启动、可演示的 observability starter
4. 运行态、审批、流订阅等状态变化要进入可观测面，而不只留在日志或存储里

## 架构概览

Phase 5 的主链如下：

```text
Gateway execution lifecycle
  -> ExecutionMetricsService records metrics
  -> traceId enters HTTP / Dubbo / spans / logs
  -> control-dashboard renders Mission Control
  -> Grafana dashboard consumes Prometheus / Tempo
  -> Trace Bridge links execution focus to Grafana drill-down
```

职责分布：

- `dish-gateway/observability`
  - 负责 execution metrics 采集
- `dish-gateway/config`
  - 负责 trace header 入口处理
- `dish-gateway/static/control-dashboard.html`
  - 负责 Mission Control 与 Trace Bridge 页面
- `ops/observability`
  - 负责本地 Prometheus / Grafana / OTLP / Tempo 启动资源

## 模块职责与边界

### `ExecutionMetricsService`

当前已可验证的指标职责包括：

- execution started
- execution outcome
- node transitions
- node latency
- approval decisions
- stream subscribers

它不负责：

- 业务编排本身
- 检索质量评估本身

### Trace 透传

Phase 5 已明确统一约定：

- HTTP: `X-Trace-Id`
- Dubbo attachment: `traceId`
- 日志 MDC: `traceId`

对应代码与配置锚点包括：

- [TraceIdFilter.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/main/java/com/example/dish/gateway/config/TraceIdFilter.java)
- 各模块 `application.yml` 中的 trace header 配置

### Mission Control 与 Trace Bridge

当前控制台与 Grafana 的桥接不是抽象概念，而是具体页面与 dashboard 变量协同：

- `control-dashboard.html` 负责控制台视图和 bridge 入口
- `dish-agent-mission-control.json` 负责 dashboard 变量与 drill-down

当前 bridge 的关键信息包括：

- traceId
- executionId
- targetAgent
- focusService
- nodeId

### `ops/observability`

该目录当前已提供：

- docker compose
- Prometheus 配置
- Grafana dashboard
- OTLP collector 配置
- Tempo 配置

这意味着 Phase 5 交付的是一套“可启动、可观察、可演示”的 starter，而不仅是代码里埋点。

## 核心数据流与接口契约

### Metrics 数据流

Gateway 在 execution lifecycle 中调用 `ExecutionMetricsService`：

1. execution started
2. node status transition
3. approval decision
4. execution outcome
5. stream opened / closed

### Trace 数据流

1. HTTP 入口读取或生成 `X-Trace-Id`
2. Gateway 关键步骤创建 span
3. Dubbo attachment 带着 `traceId` 往下游传
4. Provider 侧恢复 trace 语义

### Dashboard / Grafana 链接流

1. Mission Control 选中 execution / node
2. 页面把关键变量带进 Grafana URL
3. Grafana dashboard 基于变量做 focused drill-down

## 失败模式与恢复行为

Phase 5 需要显式处理的失败模式包括：

1. metrics 记录不完整
   - 会削弱排障能力，但不应中断业务执行主链
2. traceId 缺失
   - 入口应生成或回退，而不是让后续链路完全丢失关联标识
3. dashboard 存在但 Grafana / Tempo 未启动
   - 本地演示能力受限，但控制台主界面仍可工作
4. 某些指标或变量改名
   - 可能让 Grafana bridge 失效，因此需要把 dashboard JSON、starter 文档和代码一起看成一组资产

## 测试影响

这一阶段最关键的测试关注点包括：

1. lifecycle / approval / stream 等 metrics 被正确记录
2. traceId 约定在代码与配置中一致
3. Mission Control 页面包含 trace bridge 语义
4. observability starter 资源齐备

现有测试和资源锚点：

- [ExecutionMetricsServiceTest.java](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/test/java/com/example/dish/gateway/observability/ExecutionMetricsServiceTest.java)
- [ops/observability/README.md](/Users/ccomma/Desktop/dish-agent/ops/observability/README.md)
- [dish-agent-mission-control.json](/Users/ccomma/Desktop/dish-agent/ops/observability/grafana/dashboards/dish-agent-mission-control.json)
- [control-dashboard.html](/Users/ccomma/Desktop/dish-agent/dish-gateway/src/main/resources/static/control-dashboard.html)

## Trade-off 与未选方案

### 为什么先做 observability starter，而不是直接做完整质量平台

因为在 Phase 5 这个时间点，更现实也更高价值的问题是：

- 能不能看到 execution 生命周期
- 能不能顺着 trace 定位问题
- 能不能让平台能力被人真实使用和展示

而不是先建设一整套评测、灰度和生命周期平台。

### 为什么把 Trace Bridge 做成页面和 dashboard 的协同资产

因为目标不仅是让机器采集数据，还要让研发、运维、学习者和面试官都能直观看到“系统如何从控制台跳到具体链路”。

## 与后续阶段的关系

Phase 5 让平台从“可回放”进一步变成“可观察、可解释、可演示”。在此基础上，后续才值得继续建设：

- 检索质量评测与 acceptance 量化
- Agent 生命周期管理
- 灰度发布与自动回滚
- 更完整的平台质量治理

这些方向应进入后续 roadmap / DESIGN 的长期演进层，而不是回写成当前 historical phase 的已完成事实。
