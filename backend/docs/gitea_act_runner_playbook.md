# Gitea Actions 自托管 Runner 与 CI 工作流手册

> 可复用运维文档。覆盖内网 Gitea Actions、两台自托管 Runner（组织级 `mint-win-runner`、仓库级 `ykb`）、仓库工作流、令牌模型、启停与排障。  
> 快照日期：**2026-09-04**。密钥只写名称与用途，**不写入明文**。

关联文档：

- P0 门禁命令与值班步骤：[`rpm_p0_runbook.md`](rpm_p0_runbook.md)（CI 侧 DryRun 对应其中 §2.3）
- SCA 豁免台账：[`security_exemption_ledger.md`](security_exemption_ledger.md)
- 会话索引：[`rpm_session_handoff.md`](rpm_session_handoff.md)

---

## 1. 双远程与两套 Actions

本仓库同时推到两个远程，**工作流 YAML 是同一套**（仓库根 `.github/workflows/`），执行环境完全不同。

| 远程 | URL | 谁跑 job | 典型用途 |
|------|-----|----------|----------|
| `origin`（主协作） | `http://172.16.17.101:8418/HK_developers/Research_projectmanagement.git` | 内网 Gitea Actions + 自托管 Runner | 公司内 push / PR |
| `github`（镜像） | `https://github.com/M1ntykb/Rpm.git` | GitHub 托管 `ubuntu-latest` | 出网构建、不依赖本机 Docker |

Gitea 与 GitHub 都只扫描**仓库根** `.github/workflows/*.yml`。本仓库没有 `.gitea/workflows/`。

**不会被拾取：** `backend/.github/workflows/rpm-p0-guard.yml` 位于子目录，Gitea/GitHub 都不会跑它。其中的「ruoyi-rpm 单测 + `self-hosted` 全量门禁」目前是死配置。`backend/README.md` 第 9 条若仍写「PR DryRun + 单测」，以仓库根工作流为准：根上的 P0 Guard **没有** Maven 单测 job。

```
push / PR
   ├─ origin  → Gitea (172.16.17.101:8418)
   │              └─ 仅「在线 + 标签与 runs-on 一致」的 Runner 领任务
   │                    mint-win-runner（组织级，标签 ubuntu-latest / java-maven，本机，现离线）
   │                    ykb（仓库级，标签 kby:host，172.16.17.102 Docker，现空闲）
   │                    actTest（用户 guantao，标签 Gt:host，同机 Docker，非本仓库）
   └─ github  → GitHub Actions 托管 runner（需能访问 github.com）
```

Gitea 按 **实例 / 组织 / 仓库** 三级注册 Runner。仓库级只服务该仓库；组织级可被组织下各仓库使用。job 的 `runs-on` 必须命中 Runner 标签，否则一直 Waiting。

---

## 2. Runner 资产台账

内网 Gitea 上与本仓库相关的 Runner 目前有两台，作用域和标签都不同，**不能互相顶替**。

| 名称 | ID | 类型 | 版本 | 标签 | 2026-09-04 状态 | 能否领现行 YAML |
|------|----|------|------|------|-----------------|-----------------|
| `mint-win-runner` | 1 | 组织 | v3.3.1 | `ubuntu-latest`, `java-maven` | **离线** | 能（标签匹配），但进程未在跑 |
| `ykb` | 3 | **仓库** | v0.6.1 | **`kby`（实为 `kby:host`）** | **空闲 / 在线**（`172.16.17.102` Docker） | **不能**（现行 job 全是 `ubuntu-latest` / `windows-latest`） |
| `actTest` | 2 | 用户（`guantao`） | v0.6.1 | `Gt`（实为 `Gt:host`） | 空闲 / 在线（同机 Docker） | 不能（与本仓库 YAML 无关） |

### 2.1 `mint-win-runner`（组织级，id=1）

| 项 | 值 |
|----|----|
| 名称 | `mint-win-runner` |
| Gitea Runner ID | `1` |
| UUID | `c72dca61-ca85-4694-a248-e154a6e7c98e` |
| 类型 | 组织（`HK_developers`） |
| 程序 | `gitea-runner` **v3.3.1**（Windows amd64） |
| 安装目录 | `D:\tools\gitea-runner\`（**不在 Git 仓库内**） |
| 实例地址 | `http://172.16.17.101:8418` |
| 并发 | `capacity: 1`（多 job 串行） |
| 超时 | `3h` |
| 宿主 | 开发者 Windows 机（**不是** Gitea 宿主机 172.16.17.101） |
| 依赖 | Docker Desktop（**Linux 容器**）、能访问 Gitea；拉 GitHub Action 时还需本机代理 |

标签（写在 `.runner`，注册后可改文件再重启 daemon）：

| 标签 | 任务容器镜像 | 当前 YAML 是否使用 |
|------|----------------|--------------------|
| `ubuntu-latest` | `docker://node:20-bookworm` | **是**（所有现行 job） |
| `java-maven` | `docker://gitea-runner-java-node:21` | **否**（曾给后端单测用，后为兼容 GitHub 改为 `ubuntu-latest` + `setup-java`） |

自定义镜像配方：`D:\tools\gitea-runner\Dockerfile.java-maven-node`（`maven:3.9.9-eclipse-temurin-21` + 从 `node:20-bookworm` 拷 Node，避免在容器里 `apt`）。

身份文件：`D:\tools\gitea-runner\.runner`（含 runner 长期 token，**禁止提交、禁止贴到聊天**）。锁文件：`.runner.lock`。

2026-09-04 本机状态：Gitea UI **离线**；无 `gitea-runner` 进程；`daemon.err.log` 最后一条为 `2026-08-28 17:35:10` `shutdown initiated`；无 `GITEA-ACTIONS-*` 容器。离线时 push 最多留下 Waiting，不会在本机起容器。

### 2.2 `ykb`（仓库级，id=3）

2026-09-04 16:30 用仓库 Runners 页 Registration Token，经 **1Panel 应用商店** 在 **`172.16.17.102`** 上拉起（令牌明文不入库；`.env` 里仍保存着登记码，用过后请在 Gitea UI 重置，并考虑从 compose 环境变量里拿掉）。

2026-09-04 16:44 已 SSH 登录 `root@172.16.17.102` 核实（口令不入库）。

| 项 | 核实值 |
|----|--------|
| 名称 | `ykb` |
| Gitea Runner ID | `3` |
| UUID | `f6171ac3-bbed-427a-a704-a8871998ae92` |
| 类型 | **仓库**（`repo_id=16` → `HK_developers/Research_projectmanagement`） |
| 程序 | 官方镜像 **`gitea/act_runner:0.6.1`**（容器内 `/usr/local/bin/act_runner daemon`） |
| 宿主 | **`172.16.17.102`**（hostname `CentOS7`，系统 **openEuler 24.03 LTS**，内核 6.6；与 MySQL/Redis/Nacos/MinIO 等同机） |
| 容器名 | `kb`（`RestartPolicy=always`） |
| 安装 / compose | `/home/1panal/1panel/apps/act_runner/act_runner_kb/`（路径是 `1panal`，少一个 e） |
| 数据目录 | `.../act_runner_kb/data/data/` 挂到容器 `/data`（仅有 `.runner`，**没有**自定义 `config.yaml`） |
| 身份文件 | `/data/.runner`（宿主机同上 data 目录） |
| 实例地址 | `http://172.16.17.101:8418` |
| 标签（UI） | `kby` |
| 标签（`.runner`） | **`kby:host`**（未写 `docker://...` 时 act_runner 默认 **host 执行器**：job 在 Runner 容器内直接跑，不另起 job 容器） |
| 是否 Docker | **是**：容器跑 daemon，并挂载 **`/var/run/docker.sock`**（具备调用宿主机 Docker 的能力） |
| 并发 | **`capacity: 1`**（镜像默认；无自定义 config） |
| 超时 | **3h**（镜像默认） |
| compose 资源上限 | `CPUS=0`、`MEMORY_LIMIT=0`（**未限制** CPU/内存） |
| 网络 | 加入 1Panel 外部网络 `1panel-network` |
| 空闲占用（16:44） | CPU ≈ 0.1%，内存 ≈ **12 MiB**（宿主机 62 GiB / 24 核，当时 load ≈ 0.13） |
| `last_active` | 从未跑过任务（Gitea 库为 epoch） |

管理入口：仓库 `Research_projectmanagement` → **设置 → Actions → Runners**。1Panel：应用 `act_runner` 实例目录 `act_runner_kb`。

启停（在 `102` 上）：

```bash
cd /home/1panal/1panel/apps/act_runner/act_runner_kb
docker compose ps
docker compose restart    # 或 docker restart kb
docker compose down       # 停止并删除容器（数据目录仍在）
docker compose up -d      # 再拉起
```

**标签不匹配（必读）：** 仓库根工作流现行 `runs-on` 是 `ubuntu-latest`（以及 P0 全量的 `windows-latest`）。`ykb` 只有 `kby:host`，**不会领取** Security Regression / P0 DryRun / SCA。空闲是正常的。

若要让它跑现行 YAML，不要只在 UI 加一个光秃秃的 `ubuntu-latest`（仍会变成 `:host`，Maven/Node 会挤在这个小容器里，并且打在 **生产同机** 上）。应改成类似：

`ubuntu-latest:docker://docker.gitea.com/runner-images:ubuntu-latest`

即便如此，job 容器会走宿主机 `docker.sock`，和 `102` 上的 MySQL/Redis 等抢 CPU/内存/磁盘。本仓库 CI 不适合长期跑在这台业务机上。

版本 **v0.6.1** 偏旧。若后续真接到 `actions/checkout@v4`，先单独冒烟。

同机还有 **`actTest`**（容器 `1Panel-act_runner-759j`，目录 `.../act_runner/act_runner/`，标签 `Gt:host`，Gitea id=2，属用户 `guantao`）。两台都挂了 `docker.sock`，排障时不要当成一台。

### 2.3 2026-09-04 对照

| 项 | `mint-win-runner` | `ykb` |
|----|-------------------|-------|
| 作用域 | 组织 `HK_developers` | 仓库 `Research_projectmanagement` |
| 宿主 | 开发者 Windows | **`172.16.17.102`（业务机）** |
| 能否跑现行 `ubuntu-latest` job | 能（标签有），但当天离线 | 否（`kby:host`） |
| 当天已执行任务 | 0 | 0（空闲且领不到现行 job） |
| 空闲资源 | 进程未运行 | 容器约 12 MiB，可忽略；**一旦改标签接 Maven/Docker，会打在生产同机** |

---

## 3. 令牌模型（三把不同的钥匙）

不要把 UI 上看到的 Registration Token 当成「这台已注册 Runner 的密码」。

| 种类 | 在哪看到 | 用途 | 轮换后已注册 Runner 是否掉线 |
|------|----------|------|------------------------------|
| **Registration Token** | Gitea「如何启动一个运行器」弹窗 | 只用于 `gitea-runner register` 登记**新** Runner | 否。点「重置注册令牌」只作废**尚未使用**的登记码 |
| **Runner token** | 仅存在于该机 `.runner` | daemon 心跳与领任务 | 会。删 `.runner` 或泄露后需删 Gitea 上的 Runner 并重注册 |
| **仓库 Secrets** | GitHub/Gitea 仓库设置 | 工作流里的 `${{ secrets.* }}` | 无关 Runner 身份 |

历史事实（不含明文）：

- 2026-08-28 用当时的 **组织/实例级** Registration Token 注册了 `mint-win-runner`（id=1）。
- 2026-09-04 用当时仓库页弹窗里的 Registration Token 注册了 `ykb`（id=3）。两串登记码不是同一把钥匙，也不是 Runner 长期 token。
- 登记码用过即完成使命；UI 再显示另一串是正常的（重置或新生成）。已注册的 `ykb` / `mint-win-runner` 靠各自宿主上的 `.runner` 保活。
- **禁止**把任何一种 token 写入仓库、文档或群聊。若已出现在聊天记录，到对应级别的 Gitea Runners 页点一次「重置注册令牌」。

管理入口（有权限时）：

1. 站点管理 → Actions → Runners  
2. 组织 `HK_developers` → 设置 → Actions → Runners  
3. 仓库 `Research_projectmanagement` → 设置 → Actions → Runners  

仓库 Actions 列表：`http://172.16.17.101:8418/HK_developers/Research_projectmanagement/actions`

---

## 4. 本机启停（可复制）

工作目录必须是 `D:\tools\gitea-runner`，且 Docker Desktop 已是 Linux 容器模式。

### 4.1 启动 daemon

```powershell
cd D:\tools\gitea-runner
$env:NO_PROXY = '127.0.0.1,localhost,::1,172.16.17.101,172.16.17.102,172.16.0.0/16'
$env:no_proxy = $env:NO_PROXY
$env:HTTP_PROXY = ''; $env:HTTPS_PROXY = ''; $env:ALL_PROXY = ''
$env:http_proxy = ''; $env:https_proxy = ''; $env:all_proxy = ''
.\gitea-runner.exe daemon -c .\config.yaml
```

Gitea Runners 页应变为 **空闲 / 在线**。日志应出现 `declare successfully` 一类登记成功信息。

拉 `actions/checkout` 等 GitHub Action 时，保持本机 HTTP 代理（历史环境为 Clash `:7890`）开启；任务容器经 `host.docker.internal:7890` 出网，内网 Gitea 走 `NO_PROXY`。

### 4.2 停止

在跑 daemon 的终端 `Ctrl+C`，或结束对应 `gitea-runner.exe` 进程。正常关机日志类似：

```text
runner: mint-win-runner shutdown initiated
```

同一时间只能有一个进程占用 `.runner`。否则报：

```text
another gitea-runner process is already using ".runner"
```

### 4.3 重新注册（仅当 `.runner` 丢失或要换机器）

1. 在 Gitea Runners 页复制**当前** Registration Token（不要用聊天记录里的旧串）。  
2. 在 `D:\tools\gitea-runner` 用 `--token-file` 注册（token 放临时文件，命令结束后立刻删除）：

```powershell
cd D:\tools\gitea-runner
.\gitea-runner.exe register --no-interactive `
  --instance 'http://172.16.17.101:8418' `
  --token-file .\token.txt `
  --name 'mint-win-runner' `
  --labels 'ubuntu-latest:docker://node:20-bookworm,java-maven:docker://gitea-runner-java-node:21'
Remove-Item -Force .\token.txt
```

3. 确认 `.runner` 为 **无 BOM 的 UTF-8**（PowerShell `Set-Content` 可能写入 BOM，daemon 会读失败）。  
4. 启动 daemon（§4.1）。

**不要**把 Runner 装到 Gitea/业务应用同一台机器上跑 Maven + Docker，容易把宿主机打满。本机方案只适合临时顶；长期应换内网 Linux + Docker 的常驻 Runner。

---

## 5. `config.yaml` 要点

路径：`D:\tools\gitea-runner\config.yaml`。现行关键项：

| 键 | 现行值 / 约定 | 原因 |
|----|----------------|------|
| `runner.file` | `.runner` | 身份文件 |
| `runner.capacity` | `1` | 本机资源有限，禁止并行 job |
| `runner.timeout` | `3h` | 含首次拉镜像 |
| `runner.envs.HTTP(S)_PROXY` | `http://host.docker.internal:7890` | job 容器访问 GitHub |
| `runner.envs.NO_PROXY` | 含 `172.16.17.101`、`172.16.0.0/16` | 内网直连，不进代理 |
| `runner.github_mirror` | `https://gitea.com` | 尽量从 Gitea 官方镜像拉 Action |
| `container.network` | **留空** | 由 runner 自建 user-defined 网络 |
| `container.options` | `--add-host=host.docker.internal:host-gateway` | Windows Docker 访问宿主机代理 |
| `container.valid_volumes` | `**` | 避免 docker.sock 类 volume 被拒 |
| `container.force_pull` | `false` | 本机已有镜像时不强制拉 |
| `container.require_docker` | `true` | 无 Docker 则不要假在线 |

**禁止**再写 `network: bridge`：Gitea Runner 会给容器加 network-alias，Docker 默认 bridge 不支持 alias，job 容器起不来。

---

## 6. 仓库工作流清单（会被拾取）

全部在仓库根 `.github/workflows/`。`runs-on` 现行均为 GitHub/Gitea 都能认的 `ubuntu-latest`（Gitea 侧只有带该标签的 Runner 才会领；本机 `mint-win-runner` 将其映射到 `node:20-bookworm` 容器）。仓库级 `ykb` 的标签是 `kby`，与下表 job **全部错开**。

### 6.1 `security-regression.yml` — Security Regression

| 项 | 内容 |
|----|------|
| 触发 | `push` / `pull_request` → `main` `master` `develop`；`workflow_dispatch` |
| 并发 | `security-regression-${{ github.ref }}`，`cancel-in-progress: true` |
| Job 1 | **Backend security unit tests**（30 min）：禁止生产模块 `/demo`；`mvn -Pdev -DskipTests=false` 白名单安全单测 |
| Job 2 | **Frontend URL security tests**（15 min）：`plus-ui-ts` 里 `npm install` + `npm run test:unit` |
| Job 3 | **Gitleaks secret scan**（10 min）：Gitleaks **8.30.1**，`gitleaks dir --config .gitleaks.toml` |

注意：

- 根 POM 默认 `skipTests=true`，CI 必须显式 `-DskipTests=false -Pdev`。  
- 前端不提交 `package-lock.json`，故用 `npm install` 不用 `npm ci`。  
- Gitleaks 必须 `--config .gitleaks.toml`；allowlist 见仓库根 `.gitleaks.toml` / `.gitleaksignore`（仅放行本地演示凭据路径）。  
- `gitleaks dir` 需要 **≥ 8.19**，不要钉 8.18.x。

### 6.2 `security-dependency-scan.yml` — Security Dependency Scan

| 项 | 内容 |
|----|------|
| 触发 | 定时 `cron: '0 18 * * 6'`（**周日 02:00 UTC+8**）；`workflow_dispatch` |
| Job 1 | OWASP dependency-check 12.1.0（CVSS≥9 失败）；Spring Boot ≥ 3.5.16；prod 图不含 `ruoyi-demo`；Enforcer 禁 fastjson 1.x |
| Job 2 | 前端版本地板 + `npm audit --omit=dev --audit-level=high` + CycloneDX SBOM |
| Job 3 | OSV Scanner 2.3.3 + Trivy 0.73.0 扫后端 SBOM（Critical/High） |

Secrets / 配套文件：

- GitHub/Gitea secret **`NVD_API_KEY`**（NIST 免费，未配置时 OWASP 易被 NVD 限速）。  
- 豁免：`osv-scanner.toml`、`.trivyignore.yaml`，必须带到期日且在 `security_exemption_ledger.md` 有对应行。

### 6.3 `rpm-p0-guard.yml` — RPM P0 Guard

| 项 | 内容 |
|----|------|
| 触发 | 同上三分支的 push/PR；`workflow_dispatch`（可选完整门禁） |
| 并发 | `rpm-p0-guard-${{ github.ref }}`，可取消进行中的 run |
| Job `p0-dryrun` | `runs-on: ubuntu-latest`；`rpm_p0_guard.ps1 -DryRun`（不连 HTTP/MySQL） |
| Job `p0-full` | 仅 `workflow_dispatch` 且 `run_full=true`；`runs-on: windows-latest`；需要 secret **`RPM_MYSQL_PWD`** 且 runner 上有 `mysql` CLI |

完整门禁默认 `BaseUrl=http://127.0.0.1:8080`、主库 `ry_vue_5.x`、从库 `rpm_research_project`。GitHub 托管 `windows-latest` **通常没有** 内网 MySQL/后端，完整门禁应在能连库的自托管环境跑，或继续用本机 [`rpm_p0_runbook.md`](rpm_p0_runbook.md) §2.1。

工作流文件头注释写「对齐 runbook 第 8.2 节」——当前 runbook **没有 §8.2**，实际对齐的是 **§2.3 DryRun**。

### 6.4 一次 push 会排队多少 job？

向 `master`/`main`/`develop` push 时，Gitea 会创建：

- Security Regression × **3** 个 job  
- P0 Guard × **1** 个 DryRun  

合计 **4** 个待领任务。本机 `mint-win-runner` `capacity=1` 时会串行；GitHub 托管则可并行。定时 SCA 只在周日凌晨触发，与工作日下午无关。

`ykb` 在线也不会消化这 4 个任务，除非改标签或改 `runs-on`（见 §2.2）。

---

## 7. 仓库内相关文件

| 路径 | 作用 |
|------|------|
| `.github/workflows/security-regression.yml` | 安全回归（会被拾取） |
| `.github/workflows/security-dependency-scan.yml` | 依赖/SCA（会被拾取） |
| `.github/workflows/rpm-p0-guard.yml` | P0 DryRun + 可选全量（会被拾取） |
| `backend/.github/workflows/rpm-p0-guard.yml` | 旧副本，**不会被拾取** |
| `.gitleaks.toml` / `.gitleaksignore` | 秘密扫描配置 |
| `osv-scanner.toml` / `.trivyignore.yaml` | SCA 豁免 |
| `backend/docs/security_exemption_ledger.md` | 豁免必须登记处 |
| `backend/script/shell/rpm_p0_guard.ps1` | P0 门禁脚本 |
| `backend/script/shell/assert_no_demo_mappings.py` | 生产源码禁止 `/demo` |
| `backend/script/shell/sca_high_gate.py` | OSV 报告门禁 |

本机（不在 Git）：

| 路径 | 作用 |
|------|------|
| `D:\tools\gitea-runner\gitea-runner.exe` | Runner 二进制 v3.3.1 |
| `D:\tools\gitea-runner\.runner` | 已注册身份（含长期 token） |
| `D:\tools\gitea-runner\config.yaml` | daemon 配置 |
| `D:\tools\gitea-runner\daemon.err.log` | 运行日志（stdout 可能为空，看 err） |
| `D:\tools\gitea-runner\Dockerfile.java-maven-node` | `java-maven` 镜像 |

远程 `172.16.17.102`（不在 Git）：

| 路径 | 作用 |
|------|------|
| `/home/1panal/1panel/apps/act_runner/act_runner_kb/docker-compose.yml` | `ykb` / 容器 `kb` |
| `/home/1panal/1panel/apps/act_runner/act_runner_kb/.env` | 实例 URL、名称、标签；含 Registration Token（勿拷贝进仓库） |
| `/home/1panal/1panel/apps/act_runner/act_runner_kb/data/data/.runner` | `ykb` 身份（id=3，标签 `kby:host`） |
| `/home/1panal/1panel/apps/act_runner/act_runner/` | 同机另一台 `actTest`（容器 `1Panel-act_runner-759j`） |

---

## 8. 如何查「触发了多少次」

### 8.1 本机是否真的在跑

```powershell
Get-Process gitea-runner -ErrorAction SilentlyContinue
docker ps --filter 'name=GITEA'
Get-Content D:\tools\gitea-runner\daemon.err.log -Tail 40
```

有 `task N repo is HK_developers/Research_projectmanagement` 才是领到了活。

远程 `ykb`：

```bash
ssh root@172.16.17.102
docker logs --tail 80 kb
docker stats --no-stream kb
```

### 8.2 Gitea 已执行任务 API

无需登录即可列已调度任务（Waiting 未领的不一定在此列表）：

```http
GET http://172.16.17.101:8418/api/v1/repos/HK_developers/Research_projectmanagement/actions/tasks?limit=50
```

`workflow_runs[].created_at` 即触发时间。`/actions/runs` 需要登录（未授权 401）。

浏览器：仓库 **Actions** 页；Runner 管理页**没有**触发次数。

### 8.3 已核实的历史（截至 2026-09-04）

Gitea 该仓库 `actions/tasks` 共 **35** 条，**全部在 2026-08-28 09:58–11:02**（注册当天密集重跑 Security Regression）。此后 daemon 于当天 **17:35** 关闭。

| 日期 | 已执行 job 数 |
|------|----------------|
| 2026-08-28 | 35（均由当时在线的 `mint-win-runner` 领取） |
| 2026-09-04（含下午，含 `ykb` 注册之后） | **0** |

2026-09-04 14:49 有一次 `origin/master` 提交 `86b5135`。若当时 Runner 离线，最多留下 Waiting，不会在本机执行。

---

## 9. 已知坑（排障优先看这里）

| 现象 | 原因 | 处理 |
|------|------|------|
| 任务一直 Waiting | 无在线 Runner，或标签与 `runs-on` 不一致 | `mint-win-runner` 按 §4.1 启动；`ykb` 是 `kby:host`，领不到 `ubuntu-latest` |
| `ykb` 显示空闲但 Actions 仍黄灯 | 仓库级 Runner 标签 `kby` ≠ 工作流 `ubuntu-latest` | 不要为迁就 `kby` 改根 YAML（GitHub 会排队）；也不要在业务机上给它加无限制的 `ubuntu-latest:docker://...` |
| `102` 变卡 / 业务库抖动 | `ykb`/`actTest` 与 MySQL、Redis 同机，且挂了 `docker.sock` | 先 `docker stats kb`；有 job 时立刻 `docker compose down`；CI 不要放这台机器 |
| `Unable to clone https://github.com/actions/checkout` | 任务容器出网失败 | 开 Clash:7890；确认 `config.yaml` 代理与 `NO_PROXY` |
| `ethernets-scoped aliases are only supported for user-defined networks` | `network: bridge` | 删掉该配置，让 runner 自建网络 |
| daemon 读 `.runner` 失败 | UTF-8 BOM | 无 BOM 重写 JSON |
| `.runner` already locked | 第二个 daemon | 只留一个进程 |
| Ubuntu `apt` 502 构建镜像失败 | 容器内跑 apt | 改用现成 Maven/Node 镜像（见 Dockerfile.java-maven-node） |
| 重跑旧 commit 仍红 | Gitea「重新运行」用的是**该次 SHA** | 看最新 commit 的新 run，不要重跑旧页 |
| GitHub 上 `java-maven` 永久排队 | 托管 runner 没有该标签 | 现行 YAML 已改 `ubuntu-latest`，勿改回去 |
| 本机/Gitea 被打满 | `capacity>1` 或短时间大量重跑 | 保持 `capacity: 1`；不要把 Runner 放业务机 |

---

## 10. 安全与容量边界

- Registration Token、各机 `.runner` token、`RPM_MYSQL_PWD`、`NVD_API_KEY` 均不得进 Git。  
- `mint-win-runner` 会在 Docker 里跑仓库 CI（含 `npm install`、Maven 测试、下载 Gitleaks）。只信任本组织仓库工作流。  
- 不要为了「标签叫 ubuntu-latest」就以为是 GitHub 托管机；在 Gitea 上带该标签的是 `mint-win-runner`（本机 Windows + Docker）。  
- `ykb` 在 **`172.16.17.102`**（业务 MySQL/Redis 同机）上以 `gitea/act_runner:0.6.1` 运行，标签 **`kby:host`**，空闲时约 12 MiB。挂了宿主机 `docker.sock` 且 compose **未限制** CPU/内存；一旦改成可领取 `ubuntu-latest` 的 Docker 标签，CI 会和业务进程抢资源。  
- 怀疑「Runner 打崩服务器」时：先看 §2 哪一台在线、标签能否领任务；`102` 上查 `docker stats kb` / `docker logs kb`。空闲且标签不匹配时，几乎不是 CPU 杀手。

---

## 11. 续接检查清单

新会话或换人接手时按序勾：

1. [ ] 组织/实例 Runners：`mint-win-runner`（id=1）在线还是离线  
2. [ ] 仓库 Runners：`ykb`（id=3）是否空闲；标签是否仍为 `kby`  
3. [ ] `102` 上 `docker ps` 是否有容器 `kb`；目录 `/home/1panal/1panel/apps/act_runner/act_runner_kb`  
4. [ ] 本机是否存在 `D:\tools\gitea-runner\.runner` 且 daemon 是否在跑  
5. [ ] 需要跑现行内网 CI 时：必须有带 `ubuntu-latest` 的在线 Runner（现在只有离线的 `mint-win-runner`）；不要指望 `ykb`/`kby`，也**不要**把本仓库 Maven job 放到 `102`  
6. [ ] 不需要跑内网 CI 时：**不要**启动 `mint-win-runner` daemon  
7. [ ] 改工作流后同时考虑 Gitea 自托管与 GitHub 托管两套执行环境  
8. [ ] 查次数用 §8 API；`ykb` 用 `docker logs kb`  

---

## 修订记录

| 日期 | 说明 |
|------|------|
| 2026-09-04 | 首版：登记 mint-win-runner、三份根工作流、令牌模型、启停与 8 月 28 日 35 次任务史 |
| 2026-09-04 | 增补仓库级 Runner `ykb`（id=3，v0.6.1，标签 `kby`） |
| 2026-09-04 | SSH 核实 `ykb` 在 `172.16.17.102`：1Panel 容器 `kb`、`kby:host`、capacity=1、挂 docker.sock；同机还有 `actTest` |
