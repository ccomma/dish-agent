# ADR-003: 多路召回融合而非单一向量检索

## 状态
已接受（方向性 ADR。确认检索底座应从单路向量演进到多路召回，但具体 provider、基线数值与阶段化实现节奏以当前 phase PRD / technical design / test plan 为准）

## 背景
当前系统仍以单路向量检索为主，餐饮场景中以下 query 天然暴露出主链缺口：
- 精确菜名匹配（应走关键词通道）
- 同义词/错别字（向量对短文本不够鲁棒）
- 结构化过滤（按菜系、口味、价格范围，向量检索做不到精确过滤）

本 ADR 只回答“为什么要从单路向量演进到多路召回”，不在这里锁定未实测确认的基线数值、provider 落地顺序或某个 phase 的 acceptance 指标。

## 决策
从单路向量检索升级为 **多路召回 + RRF 融合 + 级联重排**。

进一步约束：

- canonical retrieval owner 应收敛到共享检索底座，而不是长期保留业务 Agent 的平行主检索链
- provider 选择属于 phase-level decision gate，不在本 ADR 中写死为某个既成实现
- 召回、融合、重排与降级能力可以分里程碑落地，但必须保持单一 retrieval truth，不再让多条业务主检索链长期并行

## 当前 phase 的非决策项

以下内容不由本 ADR 锁定，必须回到当前 phase 文档确认：

- 未实测确认的基线数值
- Elasticsearch 是否在当前 phase 内正式落地
- BM25 / sparse provider 的具体实现路径
- 是否新增实体感知通道或 SPLADE 等后续优化
- acceptance 指标阈值与证据记录方式

## 替代方案

**纯向量检索持续优化**：只优化 embedding 模型和 hyperparameters。成本低但天花板明显，短文本、精确匹配、结构化过滤场景仍然受限。

**端到端 RAG（生成式检索）**：让 LLM 直接输出检索结果。精度可能高但延迟不可控（每次检索都要 LLM 推理），不适合低延迟餐饮场景。

## 后果

- 系统需要从“单路向量”演进到“多路召回 + 统一融合 + 级联重排”的架构方向
- provider 决策、运维成本和验证门槛不能在 ADR 层假装已解决，必须留给当前 phase 文档和 acceptance 证据确认
- 需要持续的召回效果评估和权重调优，但具体基线与目标值以 phase-level 评测资产为准

## 后续决策

Provider 防腐 seam、Elasticsearch `match + knn` 与应用层 RRF 的适用边界由
`ADR-007-search-provider-anti-corruption-and-elasticsearch-hybrid.md` 固化。
