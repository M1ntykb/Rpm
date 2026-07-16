# OSS / MinIO 跨端访问（验收）

## 根因
- `sys_oss_config.endpoint` 为 `127.0.0.1:9000` / `host.docker.internal:9000` 时，预签名 URL 仅本机可达。
- 改写预签名主机名会破坏 AWS 签名，导致电脑端头像也不显示。

## 已落地方案
开启 `oss.browser-proxy-enabled=true` 后：
- 接口返回的头像/附件 URL 形如：`{网关}/resource/oss/content/{ossId}?e=...&s=...`
- 浏览器只访问前端同源网关（`/dev-api` 或 `/prod-api`），后端再内网读 MinIO。
- `sys_oss_config.endpoint` 可继续保持内网地址（后端上传用）。

## 验收前操作
1. **重启 IDEA 后端**（加载新代码与 yml）。
2. **重启前端 Vite**（加载 `X-Forwarded-Host` 代理头）。
3. 浏览器强刷或重新登录后上传头像。
4. 检查头像 URL 是否含 `/resource/oss/content/`（不应再是 `127.0.0.1:9000`）。

## 公网入口
若固定用 `http://server.nceii.cn`，在对应 profile 设置：
```yaml
oss:
  browser-base-url: http://server.nceii.cn/prod-api
```
或 Docker 环境变量：`OSS_BROWSER_BASE_URL=http://server.nceii.cn/prod-api`

## 点测清单
- [ ] 电脑端上传头像立即显示
- [ ] 手机局域网打开同一前端，头像正常
- [ ] 公网入口头像/附件预览正常
- [ ] 项目附件图片可预览（同源 content URL）
- [ ] kkFileView 文档预览仍可用（仍走 MinIO 预签名或 stream-base-url）
