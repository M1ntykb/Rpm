# RPM Docker 实装栈使用说明（2026-07-14）

## 架构

- 容器：**仅** `ruoyi-admin` + `ruoyi-web`（nginx）
- 数据：内网 `172.16.17.102`
  - **master** = `base_hk_project_v2`
  - **slave** = `rpm_research_project`
- Redis：`172.16.17.102:6379` DB11
- kkFileView：`http://server.nceii.cn:9997`
- OCR：镜像内 GraalVM JDK 21 + Tesseract + `script/tessdata`

本机开发仍常用 master=`ry_vue_5.x`（与远端 `base_hk_project_v2` 表结构同构）。

## 启动前预检

```powershell
$env:RPM_MYSQL_PWD='123456'
$env:RPM_REMOTE_MYSQL_PWD='Hky*2103'
cd RuoYi-Vue-Plus-5.X
.\script\shell\rpm_docker_preflight_db_sync.ps1 -Strict
```

报告：`docs/_docker_preflight_report.md`

若远端缺 `rpm_apply_form_parse_task`：

```powershell
Get-Content .\script\sql\rpm_apply_form_parse_task.sql -Raw |
  & F:\Code\mysql\bin\mysql.exe -h 172.16.17.102 -uroot "-pHky*2103" rpm_research_project
```

## 一键启动

```powershell
$env:JAVA_HOME='D:\Jdk\graalvm-jdk-21.0.10+8.1'
.\script\shell\rpm_docker_stack_up.ps1
```

可选：`-SkipPreflight` / `-SkipBuild` / `-SkipFrontend` / `-DownFirst`

首次会从 `.env.example` 生成 `docker/rpm-stack/.env`。

## 手测清单

1. http://localhost 登录 `rpm_specialist` / `rpm_manager` / `rpm_admin`
2. 材料页预览（kkFileView）
3. 扫描 PDF 异步识别进度对话框

## 常见问题

- 登录无验证码 / `NoClassDefFoundError: sun.font.SunFontManager`：镜像缺字体。`Dockerfile.admin` 已装 `fontconfig` + `dejavu-sans-fonts`；改 Dockerfile 后需 `docker compose build ruoyi-admin` 再 `--force-recreate`。验证：`Invoke-WebRequest http://127.0.0.1:8080/auth/code` 应返回 `data.img`
- 容器访问不到 `172.16.17.102`：检查 Docker Desktop 网络/VPN；必要时在宿主机 `ping`/`Test-NetConnection`
- kkFileView 0/0：配置 `KKFILEVIEW_STREAM_BASE_URL` 为 kkFileView 可达的后端地址
- OCR 失败：`docker exec -it rpm-ruoyi-admin tesseract --list-langs`
