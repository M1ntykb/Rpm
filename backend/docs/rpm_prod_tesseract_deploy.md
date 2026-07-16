# RPM 生产环境 Tesseract / tessdata 部署指南

> **状态（2026-06-29）**：本机 tessdata 与 OCR 链路已复验；生产环境 **尚未启用**（`application-prod.yml` 默认 `ocr-enabled: false`）。按本文在本机验证通过后再上生产。

## 一、前置条件

| 项 | 要求 |
|----|------|
| 服务器 OS | Linux（CentOS 7+ / Ubuntu 20.04+ 推荐） |
| Java | JDK 21（与 ruoyi-admin 一致） |
| 磁盘 | tessdata 约 **80MB**（chi_sim + eng + osd） |
| 内存 | OCR 单次 parse 峰值约 **500MB～1GB**（视 PDF 页数） |
| 网关 | Nginx `proxy_read_timeout` **≥ 600s**（扫描 PDF OCR 约 7～10 分钟） |
| MinIO | 与后端同网，申报表 PDF 可下载 |

## 二、本机验证清单（上生产前必做）

在 Windows 开发机完成以下步骤，确认 OCR 链路正常：

```powershell
cd F:\Code\RuoYi-Vue-Plus-5.X\RuoYi-Vue-Plus-5.X

# 1. tessdata 与 Tesseract
.\script\shell\rpm_ocr_health_check.ps1 -CheckTesseractInstall

# 2. 单测（无需后端）
$env:JAVA_HOME="D:\Jdk\graalvm-jdk-21.0.10+8.1"
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
$env:TESSDATA_PREFIX="F:\Code\RuoYi-Vue-Plus-5.X\RuoYi-Vue-Plus-5.X\script\tessdata"
mvn -pl ruoyi-modules/ruoyi-rpm -am test -Pdev `
  "-Dtest=RpmApplyFormTesseractSupportTest,RpmApplyFormTesseractOcrTextExtractorTest,RpmApplyFormPdfMemberParserTest" `
  "-DskipTests=false" "-Dsurefire.failIfNoSpecifiedTests=false"

# 3. Debug CLI（约 7min，无需后端）
mvn -pl ruoyi-modules/ruoyi-rpm -q compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java `
  "-Dexec.mainClass=org.dromara.rpm.service.support.applyform.RpmApplyFormOcrParseDebugCli" `
  "-Dexec.args=ruoyi-modules/ruoyi-rpm/target/rpm-scan-applyform.pdf"
# 期望：recognized≥8，members 7～10，templateName 含 OCR

# 4. HTTP 冒烟（需 MinIO + ruoyi-admin :8080）
.\script\shell\rpm_applyform_scan_ocr_smoke.ps1 -Strict
# 期望：8/8 pass，memberList 7～10
```

**2026-06-29 本机 Debug CLI 基线**：`recognized=12`，`members=8`，`projectName=科研项目管理系统`。

## 三、生产服务器安装 Tesseract

### 方式 A：包管理器（推荐）

**Ubuntu / Debian：**

```bash
sudo apt update
sudo apt install -y tesseract-ocr tesseract-ocr-chi-sim tesseract-ocr-eng
tesseract --version
tesseract --list-langs   # 应含 chi_sim、eng
```

**CentOS / RHEL：**

```bash
sudo yum install -y epel-release
sudo yum install -y tesseract tesseract-langpack-chi_sim
tesseract --version
```

### 方式 B：项目自带 tessdata（与 dev 一致）

若服务器无法访问 apt 源或需固定版本，将本机 `script/tessdata/` 同步到服务器：

```bash
# 在开发机（PowerShell 示例，按实际 SSH 用户修改）
scp -r script/tessdata user@172.16.17.102:/opt/rpm/tessdata
```

服务器目录结构：

```
/opt/rpm/tessdata/
  chi_sim.traineddata
  eng.traineddata
  osd.traineddata          # 可选
```

## 四、生产 application-prod.yml 配置

文件：`ruoyi-admin/src/main/resources/application-prod.yml`

**启用 OCR 时修改（当前默认关闭）：**

```yaml
rpm:
  apply-form:
    max-members-hint: 10
    ocr-enabled: true          # 原 false
    ocr-tesseract:
      enabled: true            # 原 false
      # Linux 推荐显式路径；auto 会探测 /usr/share/tesseract-ocr/*/tessdata
      datapath: /opt/rpm/tessdata
      language: chi_sim+eng
      dpi: 300
      max-pages: 10
      page-seg-mode: 3
      member-region-enabled: true
      member-region-dpi: 500
      member-region-page: 3
      member-region-top-ratio: 0.38
      member-region-bottom-ratio: 0.96
      member-region-page-seg-mode: 4
```

**环境变量替代（便于容器 / 多环境）：**

```bash
export TESSDATA_PREFIX=/opt/rpm/tessdata
# datapath 可保持 auto，Java 会优先读 TESSDATA_PREFIX
```

## 五、Nginx 网关超时

扫描 PDF OCR 单次请求约 **420～600 秒**，网关超时不足会返回 504。

```nginx
location /prod-api/ {
    proxy_pass http://ruoyi-backend:8080/;
    proxy_read_timeout 600s;
    proxy_connect_timeout 60s;
    proxy_send_timeout 600s;
    client_max_body_size 50m;
}
```

前端 axios 申报表 parse 接口建议 `timeout: 600000`（若尚未配置）。

## 六、部署与重启

```bash
# 1. 上传新 jar（含 ruoyi-rpm OCR 代码）
# 2. 确认 tessdata 就绪
bash script/shell/rpm_prod_tesseract_check.sh

# 3. 重启 ruoyi-admin（Java 21）
systemctl restart ruoyi-admin   # 或实际启动脚本

# 4. 可选：调用 OCR 配置探针（若已实现）
curl -H "Authorization: Bearer $TOKEN" \
  http://127.0.0.1:8080/rpm/config/apply-form-ocr
```

## 七、生产验收

| 步骤 | 预期 |
|------|------|
| `tesseract --list-langs` | 含 chi_sim |
| 后端启动日志 | 无 `Tesseract OCR unavailable` |
| 申报页上传 **扫描 PDF** | 预览弹窗、parseNotes 含 OCR 提示 |
| 成员列表 | 7～10 人；前端 **不默认勾选** memberList |
| docx / 文本层 PDF | 行为与改前一致 |
| 耗时 | 首次 OCR ≤10min 内返回 200 |

## 八、回滚

若 OCR 导致 CPU/内存压力或识别质量不可接受：

1. `application-prod.yml` 改回 `ocr-enabled: false`、`ocr-tesseract.enabled: false`
2. 重启 ruoyi-admin（无需卸载 Tesseract）
3. 业务口径：扫描 PDF 改上传 docx 或手工录入

## 九、故障排查

| 症状 | 处理 |
|------|------|
| 520308「OCR 模块未启用」 | 检查 `enabled: true` 且 jar 含 Tess4j 实现 |
| tessdata path not found | 设置 `datapath` 或 `TESSDATA_PREFIX` |
| 504 Gateway Timeout | 调大 Nginx `proxy_read_timeout` |
| Invalid memory access | 重启 ruoyi-admin（Tesseract native 状态异常） |
| 成员 14+ 噪声 | 确认 ruoyi-rpm 含 P1 merge 封顶代码（2026-06-26） |

## 十、相关文档

- 开发配置：`docs/rpm_ocr_configuration_guide.md`
- 会话交接：`docs/rpm_session_handoff2.md`（§2026-06-26 P2）
- 健康检查：`script/shell/rpm_ocr_health_check.ps1`（Windows）
- 生产检查：`script/shell/rpm_prod_tesseract_check.sh`（Linux）
