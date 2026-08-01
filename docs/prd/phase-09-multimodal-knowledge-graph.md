# Phase 9 PRD：多模态资产与知识图谱

## 阶段目标

在 Phase 6 统一检索边界内增加 tenant-scoped 知识实体、关系、多跳路径和受治理图文资产元数据，使复杂餐饮关系问题获得可解释图谱扩展，同时保持 provider 可替换和原有混合排序不变。

## 范围

- 结构化 node/edge/asset 写入、查询和幂等删除合同。
- tenant 隔离、版本、来源 trace、URI/MIME/checksum 校验。
- 最大 3 hop、节点和结果数量受限的路径查询，返回完整证据路径。
- 图谱扩展作为检索候选来源，不直接生成答案、不绕过统一 rerank。
- in-memory 测试实现与 Neo4j HTTP/Cypher 可配置适配。
- 图文输入只登记对象存储 URI 和可检索 alt text；不在应用内保存二进制。

## 非范围

- OCR、视觉大模型、图片向量、对象存储上传、视频/音频。
- 无边界 Cypher、跨 tenant 图合并、自动事实推断。

## 验收标准

- 同 tenant 能写入菜品、原料、门店节点和关系，并在 1-3 hop 内返回可解释路径。
- 跨 tenant 查询为空；超 hop/超限/非法 URI 或 MIME 被拒绝。
- 重复写入按稳定 ID 更新版本，删除不误伤其他 tenant。
- 图存储异常时原有 BM25/vector 混合检索仍可用。
- Neo4j 地址提供后可切换 provider，自动化验证请求合同但不伪造真实集群结果。
