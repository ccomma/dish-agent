# Phase 6 Test Plan: RAG 2.0

## 测试目标

验证 Phase 6 在四个维度上成立：

1. 功能正确：双路召回、融合、重排、动态 TopK、chunk 策略和缓存都按预期工作
2. 契约稳定：`MemoryReadService` 对外接口兼容
3. 质量可量化：召回与排序指标有可复现的验证路径
4. 性能可接受：延迟和降级行为可测

进入实现前，必须先明确“指标如何采样”。没有固定样本、采样命令和记录口径的目标值，不能在 acceptance 中被写成已验证事实。

## 证据路径约定

当前 phase 的评测与验证证据统一归档到：

- `docs/phases/phase-06-rag-2.0/ACCEPTANCE.md`：最终验收摘要与结论
- `docs/phases/phase-06-rag-2.0/evidence/queries.md`：固定 query-set 与人工标注说明
- `docs/phases/phase-06-rag-2.0/evidence/metrics-baseline.md`：实现前或迁移前的基线采样结果
- `docs/phases/phase-06-rag-2.0/evidence/metrics-final.md`：收尾时的最终指标结果
- `docs/phases/phase-06-rag-2.0/evidence/commands.md`：实际运行命令、环境前提与采样批次说明

约束：

- 若当前阶段开始时还没有完整评测资产，`M0` 至少要先建立这些路径与记录格式
- `ACCEPTANCE.md` 只引用结论，不重复粘贴整份指标明细
- 若 ES provider 未正式落地，需在 `metrics-final.md` 中显式区分“已验证能力”和“未启用能力”

## 测试范围

### 单元测试

- RRF 融合计算
- 多通道编排降级逻辑
- 粗排 / 精排 / 动态 TopK 决策
- 各类 chunker 与 metadata 富化
- cache key、TTL、命中逻辑

### 集成测试

- Elasticsearch 与向量通道双路运行
- Memory 检索主链路接入多通道后行为稳定
- 元数据过滤检索
- 缓存开启后的读链路

### 回归测试

- `dish-memory` 现有测试持续通过
- 依赖 memory 检索的 `dish-agent-dish` 主链路不被破坏
- 单路降级时仍保持可用

## 固定样例策略

### 语料样本

- 菜单类文档
- 菜谱类文档
- 政策 / 食安类文档
- FAQ 类文档
- 覆盖精确匹配、模糊匹配、多跳需求的 query 集

固定 query-set 与人工标注说明落在 `docs/phases/phase-06-rag-2.0/evidence/queries.md`。若实现初期尚未形成结构化数据文件，可先以 Markdown 表格记录 query、期望命中文档、相关性说明与样本来源。

### 指标采样口径

- `Recall@K`、`MRR`、`NDCG@K`：基于固定 query-set 与人工标注相关文档集
- `Faithfulness`：基于固定问答样例与引用证据核对
- `检索 P95`：基于主调用链路重复采样，而不是单次观察

若当前阶段开始时还没有这些样本，应先把“基线采样脚手架 + 记录格式”纳入早期实现任务。

采样结果记录要求：

- 基线结果写入 `docs/phases/phase-06-rag-2.0/evidence/metrics-baseline.md`
- 收尾结果写入 `docs/phases/phase-06-rag-2.0/evidence/metrics-final.md`
- 所有命令、环境与批次说明写入 `docs/phases/phase-06-rag-2.0/evidence/commands.md`

### 外部依赖

- Elasticsearch：优先使用 Testcontainers
- Redis：缓存相关测试使用容器或等效可控环境
- Milvus：按现有项目测试能力决定是否走容器集成，至少保留兼容性回归路径

## 测试矩阵

| 能力 | 单元 | 集成 | 回归重点 |
|------|------|------|---------|
| Vector 通道抽象化 | 是 | 是 | 旧链路不变 |
| BM25 通道 | 是 | 是 | ES 不可用降级 |
| RRF 融合 | 是 | 是 | 去重与排序稳定 |
| 粗排 / 精排 | 是 | 是 | 精排失败回退 |
| 动态 TopK | 是 | 是 | 极端分布下稳定 |
| Chunk / Metadata | 是 | 是 | 入库与过滤一致 |
| Cache | 是 | 是 | TTL 与 freshness |

## Ownership 回归重点

- `dish-memory` 成为统一检索底座后，业务 Agent 不应继续维持独立主检索策略
- `dish-memory` 成为统一检索底座后，业务 Agent 不应继续维持独立知识预热主链
- `dish-agent-dish` 若仍保留本地上下文拼装逻辑，需验证它消费的是统一检索结果而不是平行检索链
- 同一次请求默认只允许一个 canonical retrieval result；若有 reflection 重试，也必须是对同一共享检索底座的 retry
- 当前 Phase 6 的 ownership 回归主目标以 `dish-agent-dish` 为代表性业务链；其他 Agent 只有在真正引入垂直知识检索后才需要补对应回归
- `MemoryReadService` 契约稳定与业务问答主链兼容，需要同时覆盖 `dish-memory` 与 `dish-agent-dish`

## 验证命令

```bash
# Phase 6 主验证
mvn test -pl dish-memory -am -s settings-test.xml -DfailIfNoTests=false

# 联动回归
mvn test -pl dish-agent-dish,dish-memory -am -s settings-test.xml -DfailIfNoTests=false

# 收尾全量验证
mvn test -s settings-test.xml
```

## 风险点与额外关注

1. 双路召回引入后，延迟可能先变差，需结合缓存与裁剪一起评估
2. chunk / metadata 改造可能影响已有知识入库行为，需要保留回归样本
3. 若微调能力在本阶段推进，训练与上线验证要与主 Java 测试面区分记录，避免混入常规单测口径
