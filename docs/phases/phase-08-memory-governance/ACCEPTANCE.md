# Phase 8 验收记录

## 退出标准清单

- [ ] tenant + subject 跨 session 复用且跨 tenant 隔离
- [ ] 无 subject 保持 session-only
- [ ] profile 白名单、版本冲突、TTL 和来源合同有效
- [ ] summary 仅含结构化字段，版本/TTL/索引和失败降级有效
- [ ] 删除 profile 与 summary 幂等且不误删其他数据
- [ ] profile 依赖失败不阻断聊天
- [ ] 相关测试、回归和编译通过
- [ ] 文档、提交、分支和剩余风险完整

## 实际运行命令

待实施后记录。

## 实际结果

待实施后记录，不以设计预期代替证据。

## 最终制品

- Phase 8 PRD、技术设计、测试计划、ADR-009、实现计划
- 对应代码与测试，收尾时列出

## 提交 / 分支证据

- 分支：`ccomma/phase-08-memory-governance`
- 提交与合并证据待完成后填写

## 剩余风险

- 真实 IAM header 防伪、Redis ACL/TLS 与集群一致性需部署验证。
- 自动偏好抽取和推荐属于后续能力。
