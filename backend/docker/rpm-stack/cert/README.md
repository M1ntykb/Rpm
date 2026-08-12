# TLS 证书目录（INF-01）

将生产或测试证书放到本目录：

| 文件 | 说明 |
|---|---|
| `server.crt` | 服务器证书（可含中间证书链） |
| `server.key` | 私钥（勿提交 Git） |

启用 HTTPS：在 `docker-compose.yml` 中取消 `ruoyi-web` 的 SSL 相关注释，或设置：

```powershell
$env:RPM_NGINX_SSL='1'
.\script\shell\rpm_docker_stack_up.ps1
```

勿将真实私钥提交到仓库；本目录仅保留 `.gitkeep` 与本说明。
