# MinIO SSE 运维说明（本机）

## 背景

本机原 `F:\Minio\minio.exe` 为 **2017-08** 版本，不支持 `mc encrypt set sse-s3`。
本期使用 Docker 镜像 `minio/minio:latest` + `MINIO_KMS_SECRET_KEY`（单节点内置 KMS，无需独立 KES 进程）。

## 组成

| 项 | 说明 |
|----|------|
| Compose | [`RuoYi-Vue-Plus-5.X/docker/minio-sse/docker-compose.yml`](../../../RuoYi-Vue-Plus-5.X/docker/minio-sse/docker-compose.yml) |
| 启用桶加密 | [`rpm_minio_enable_sse.ps1`](./rpm_minio_enable_sse.ps1) |
| 存量重加密 | [`rpm_minio_reencrypt_prefixes.ps1`](./rpm_minio_reencrypt_prefixes.ps1) |
| 数据卷 | Docker volume `minio_sse_data`（与旧 `F:\Minio` 目录隔离，避免旧版 FS 格式冲突） |

## 推荐切换步骤

1. **停旧进程**：结束占用 9000 的旧 `minio.exe`（2017 版不支持 SSE）。
2. **起新实例**（默认映射宿主机 9000）：
   ```powershell
   cd RuoYi-Vue-Plus-5.X\docker\minio-sse
   copy .env.example .env   # 填入 MINIO_ROOT_* 与 MINIO_KMS_SECRET_KEY
   docker compose up -d
   ```
3. **从旧实例 mirror**（若旧实例仍在其它端口）：见上文 `mc mirror`。
4. **Docker 中的 ruoyi-admin**：`sys_oss_config.endpoint` 建议为 `host.docker.internal:9000`（容器内 `127.0.0.1` 不可达宿主机/旁路容器端口映射）。可将 `rpm-minio-sse` 接入 `rpm-stack_default` 网络。
5. **开桶默认 SSE**：`docs\superpowers\scripts\rpm_minio_enable_sse.ps1`
6. **重加密前缀**：`docs\superpowers\scripts\rpm_minio_reencrypt_prefixes.ps1`
7. **验收**：`mc encrypt info`、`mc stat` 显示 `Encryption: SSE-S3`；`GET /resource/oss/download/{ossId}` 正常。

## 远端

`172.16.17.102:9000` 当前返回 HTML（非可用 MinIO S3 API），**本期未对远端执行 SSE**。远端具备现代 MinIO + KMS 后再跑同一脚本。

## KMS 密钥

`.env` 中：

```text
MINIO_KMS_SECRET_KEY=rpm-sse-key:<base64-of-32-random-bytes>
```

生成：

```powershell
python -c "import os,base64; print('rpm-sse-key:'+base64.b64encode(os.urandom(32)).decode())"
```

**勿将含真实密钥的 `.env` 提交 Git。** 丢失密钥则无法解密已有 SSE 对象。

## 远端

若远端 MinIO 版本过旧或未配 KMS，勿盲目执行 `encrypt set`。先升级并配置 KMS/KES，再跑同一套脚本（改 `-Endpoint` / `-Alias`）。

## 回滚注意

关闭桶默认加密**不会**把已加密对象变回明文。回滚需运维级处理（保留旧卷快照 / 重新 mirror 明文备份）。
