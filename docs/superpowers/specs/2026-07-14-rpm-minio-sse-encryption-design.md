# RPM 项目附件 MinIO SSE 加密存储设计

- 日期：2026-07-14
- 状态：已实现（分支 feat/rpm-minio-storage；本机 Docker `rpm-minio-sse`）
- 前置：[`2026-07-14-rpm-minio-storage-zones-design.md`](./2026-07-14-rpm-minio-storage-zones-design.md)
- 范围：MinIO **SSE-S3** 服务端加密；前缀 `rpm/`、`rpm-archive/` 存量重加密；不含应用层密钥、不含 `users/` 存量专项

## 1. 背景

分区路径与存量迁移已落地，MinIO 对象仍为**明文落盘**。既有 `api-decrypt` / 字段加密不覆盖附件字节。

## 2. 威胁模型与目标

| 目标 | 是否覆盖 |
|------|----------|
| 磁盘/备份介质被拖走后无法直接读附件内容 | 是（SSE at-rest） |
| MinIO 管理员 / 持有 accessKey 的应用读明文 | 否（仍可通过 GetObject 得明文） |
| 前端/传输层额外加密 | 否（本期不做） |

应用 `OssClient` put/get/presign/kkFileView **保持现有语义**；密文仅在 MinIO 存储层。

## 3. 决策记录

| 决策点 | 结论 |
|--------|------|
| 方案 | MinIO SSE-S3（服务端加密） |
| 范围前缀 | `rpm/`、`rpm-archive/` |
| 存量 | 同桶重加密（`mc mv --enc-s3` 或等价） |
| 同桶 `users/` | 桶默认加密开启后**新**头像也会加密；存量头像本期不重加密 |
| 应用改动 | 尽量为零；必要时修 `OssClient.copy` 与 SSE 兼容 |
| 密钥 | 本机可用 `MINIO_KMS_SECRET_KEY`（单节点）；生产建议独立 KES |

## 4. 架构

```text
ruoyi-admin (OssClient)
    │  put / get / presign（应用侧仍是「明文对象」API）
    ▼
MinIO bucket `rpm`
    │  SSE-S3 at rest
    ▼
磁盘密文 + KMS/KES 托管数据密钥
```

## 5. 运维前置

1. MinIO 版本须支持桶默认加密与 SSE-S3（**2017 及更早二进制不可用**，须升级）。
2. 启用 KMS：
   - **本机/单节点**：`MINIO_KMS_SECRET_KEY=<key-name>:<base64-32-bytes>`
   - **生产**：MinIO KES（`MINIO_KMS_KES_*`）
3. `mc encrypt set sse-s3 <alias>/rpm`
4. 存量：仅对前缀执行重加密脚本（见 §7）

## 6. 新上传行为

桶默认 SSE 开启后，对该桶的新 `PutObject` **自动**加密，含：

- `POST /rpm/oss/upload` → `rpm/` 或 `rpm-archive/`
- 同桶其它前缀的新对象（含 `users/`）——副作用，可接受

`sys_oss` 元数据不变；无需改路径规则。

## 7. 存量重加密

桶默认加密**不会**改写已有对象。须：

```text
mc mv --enc-s3 "<alias>/rpm/rpm" "<alias>/rpm/rpm"
mc mv --enc-s3 "<alias>/rpm/rpm-archive" "<alias>/rpm/rpm-archive"
```

脚本：[`../scripts/rpm_minio_enable_sse.ps1`](../scripts/rpm_minio_enable_sse.ps1)、[`../scripts/rpm_minio_reencrypt_prefixes.ps1`](../scripts/rpm_minio_reencrypt_prefixes.ps1)

建议低峰执行；大对象耗时与磁盘 IO 需预留窗口。

## 8. 与应用代码关系

- 默认不改上传/下载/预览链路。
- `OssClient.copy`（路径迁移）：开启 SSE 后若 copy 产物未加密，应在 copy 请求带上 SSE，或依赖「目标桶默认加密」使 copy 结果落密；以实现时验收为准。
- Docker 访问本机 MinIO：`host.docker.internal:9000`（与加密正交）。

## 9. 验收

1. `mc encrypt info <alias>/rpm` → `sse-s3`
2. 抽样 `rpm/`、`rpm-archive/`：`mc stat` 可见服务端加密；应用下载/预览内容正确
3. 新上传项目附件自动带 SSE
4. 关桶默认加密**不会**解密存量；回滚需运维级处理（勿假设「关掉即明文」）

## 10. 明确不做

- 应用层 AES / SSE-C / 前端加密上传
- `users/` 存量重加密
- 为加密拆独立桶
- 改动 RPM 分区路径规则

## 11. 与前序设计关系

本设计是分区与迁移之后的 **at-rest 加密** 补充；不替换路径与 migrate API。

## 12. 落地说明

- 设计实现分支：`feat/rpm-minio-storage`
- Compose：[`RuoYi-Vue-Plus-5.X/docker/minio-sse/`](../../../RuoYi-Vue-Plus-5.X/docker/minio-sse/)（`MINIO_KMS_SECRET_KEY` 单节点 KMS）
- 脚本：[`rpm_minio_enable_sse.ps1`](../scripts/rpm_minio_enable_sse.ps1)、[`rpm_minio_reencrypt_prefixes.ps1`](../scripts/rpm_minio_reencrypt_prefixes.ps1)
- 运维手册：[`rpm_minio_sse_ops.md`](../scripts/rpm_minio_sse_ops.md)
- 应用：`OssClient.copy` 显式 `ServerSideEncryption.AES256`，保证路径迁移 copy 仍落密
- **本机 2026-07-14**：已从旧 2017 `minio.exe` 切换为 Docker SSE 实例（端口 9000）；`rpm/`、`rpm-archive/` 存量已重加密为 SSE-S3
