# Phase 10 PRD：平台化与评测体系

## 目标

把现有 Agent、工具和质量证据从散落配置提升为 tenant-scoped 控制面合同：可登记版本、可确定性灰度、可治理工具、可提交离线评测并查询趋势，为发布和回滚提供可审计依据。

## 范围

- Agent release 登记、激活、冻结、回滚和按 tenant/session 的确定性灰度解析。
- Tool catalog 的 owner、风险级别、状态和允许 Agent 列表治理。
- 版本化 evaluation dataset/run/observation，计算成功率、意图准确率、延迟分位数和样本量。
- tenant 隔离、幂等版本、trace/source、低基数指标和审计结果。
- 所有控制面写操作要求可信入口注入 operator identity 与 `platform-admin` 角色；应用拒绝无角色写入。
- in-memory 测试存储与 Redis 可配置持久化；Gateway 提供 control-plane HTTP 门面。

## 非范围

- 自动修改生产流量、自动批准高风险工具、真实在线 A/B 平台、模型训练。
- 伪造真实 benchmark 结果或外部监控数据。

## 验收

- 相同 tenant/session 在同一 rollout 配置下稳定命中同一版本；0/100% 和回滚可验证。
- 非 ACTIVE release、禁用工具和未授权 Agent 不可被解析。
- 评测指标由原始 observation 确定性计算，空样本/跨 tenant/重复提交受控。
- Redis 地址提供后可接入，真实集群一致性与流量接线作为部署验收。
