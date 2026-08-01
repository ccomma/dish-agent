# ADR-011：tenant 灰度采用确定性哈希解析

## 状态

Accepted — 2026-08-01

## 决策

灰度由 tenant + subject/session + agentName 的稳定 SHA-256 桶解析，不使用随机数或进程本地状态。发布事实和评测事实归 control plane 合同与 `dish-memory` 存储；部署系统决定何时调用激活，不由对话请求自动审批发布。

## 结果

同一主体在配置不变时版本稳定，可审计和回滚；代价是跨 tenant 的总体百分比只近似目标值。
