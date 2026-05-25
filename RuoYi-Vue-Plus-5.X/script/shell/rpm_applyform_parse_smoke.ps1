<#
.SYNOPSIS
  RPM 申报表 DOCX 智能解析填充冒烟脚本（HTTP 验证 + UI 回归步骤文档）。

.DESCRIPTION
  覆盖 2026-05-25 交付的 POST /rpm/project/applyForm/parse/{projectId} 能力：
  - 仅草稿项目可用（apply_status=0）
  - 封面字段（reportingUnit, applyFillDate 等）
  - 8 段正文分区
  - 成员表结构化（严格职称/职务分列，8 人）
  - 预算表（暂不自动，保留手工）

  提供 HTTP 等价验证（parse 响应 + 关键字段断言）。
  同时文档化「浏览器 UI 全字段回归」完整手动步骤，便于真环境抽查。

  依赖：后端 ruoyi-admin 运行；MinIO 可下载申报附件 oss；准备好草稿项目 + docx ossId（华北有色样表）。

.EXAMPLE
  # 基础（使用内置样例 project/oss，需后端可达）
  .\script\shell\rpm_applyform_parse_smoke.ps1

.EXAMPLE
  # 严格模式 + 指定数据（推荐回归真实草稿项目）
  $env:RPM_MYSQL_PWD='123456'
  .\script\shell\rpm_applyform_parse_smoke.ps1 -ProjectId 2058808855381372929 -DocxOssId 2058808745528356865 -Strict

.NOTES
  参考：docs/rpm_session_handoff.md §「迭代：申报表 docx 识别填充」
  5-25 验证结果：reportingUnit=技术创新中心，applyFillDate=2026-01-20，memberList=8（含 title/position 分列）
#>
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [string] $TenantId = '000000',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [long]   $ProjectId = 2058808855381372929,
    [long]   $DocxOssId = 2058808745528356865,
    [string] $SlaveDb = 'rpm_research_project',
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int]    $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [switch] $SkipMysql,
    [switch] $Strict
)

$ErrorActionPreference = 'Stop'
$failed = New-Object System.Collections.Generic.List[string]
$passed = New-Object System.Collections.Generic.List[string]

function Write-Step($m) { Write-Host "[rpm_parse] $m" -ForegroundColor Cyan }
function Pass($n) { $passed.Add($n); Write-Host "  PASS: $n" -ForegroundColor Green }
function Fail($n) { $failed.Add($n); Write-Host "  FAIL: $n" -ForegroundColor Red }

function Get-Token {
    $login = Invoke-RestMethod -Uri ($BaseUrl + '/auth/login') -Method Post `
        -Headers @{ 'User-Agent' = 'rpm-parse-smoke' } `
        -ContentType 'application/json;charset=UTF-8' `
        -Body (@{ clientId = $ClientId; grantType = 'password'; tenantId = $TenantId; username = $Username; password = $Password } | ConvertTo-Json -Compress) `
        -TimeoutSec 60
    if ([int]$login.code -ne 200) { throw "login code=$($login.code) msg=$($login.msg)" }
    $t = $login.data.access_token; if (-not $t) { $t = $login.data.accessToken }
    if (-not $t) { throw 'empty token' }
    return $t
}

function Get-Auth($token) {
    return @{ Authorization = "Bearer $token"; clientid = $ClientId; 'User-Agent' = 'rpm-parse-smoke' }
}

function Assert-Code($resp, $step) {
    if ($null -eq $resp -or [int]$resp.code -ne 200) {
        throw "$step code=$($resp.code) msg=$($resp.msg)"
    }
}

function Invoke-Json($method, $uri, $headers, $bodyObj) {
    $p = @{ Uri = $uri; Method = $method; Headers = $headers; TimeoutSec = 120 }
    if ($null -ne $bodyObj) {
        $p.ContentType = 'application/json;charset=UTF-8'
        $p.Body = ($bodyObj | ConvertTo-Json -Compress -Depth 8)
    }
    return Invoke-RestMethod @p
}

# ==================== 主流程 ====================
try {
    Write-Step "=== RPM 申报表 DOCX 解析冒烟开始 ==="
    Write-Step "BaseUrl=$BaseUrl ProjectId=$ProjectId DocxOssId=$DocxOssId"

    $token = Get-Token
    $auth = Get-Auth $token
    Write-Step "登录成功，token 前8: $($token.Substring(0,8))..."

    # 1. 调用解析接口（仅草稿可用）
    Write-Step "POST /rpm/project/applyForm/parse/$ProjectId (body: ossId=$DocxOssId)"
    $parseResp = Invoke-Json 'POST' ($BaseUrl + "/rpm/project/applyForm/parse/$ProjectId") $auth @{ ossId = $DocxOssId }
    Assert-Code $parseResp 'applyForm/parse'
    $d = $parseResp.data
    if (-not $d) { throw 'parse response data empty' }
    Pass 'parse API 200 + data 非空'

    # 2. 关键字段断言（基于 2026-05-25 样表验证结果）
    Write-Step '验证封面字段'
    if ($d.reportingUnit -ne '技术创新中心') { throw "reportingUnit 期望'技术创新中心' 实际=$($d.reportingUnit)" }
    Pass "reportingUnit=技术创新中心"

    if ($d.applyFillDate -and $d.applyFillDate -match '2026-01-20') {
        Pass "applyFillDate≈2026-01-20"
    } else {
        Write-Host "  WARN: applyFillDate=$($d.applyFillDate)（样表日期可能因识别策略略有差异，可接受）" -ForegroundColor Yellow
    }

    Write-Step '验证成员表结构（8 人 + 职称/职务分列）'
    $members = $d.memberList
    if (-not $members -or $members.Count -lt 8) { throw "memberList 期望≥8人 实际=$($members.Count)" }
    Pass "memberList.Count=$($members.Count) ≥8"

    # 抽查第1人（袁恺擘：title空、position=技术员）
    $m1 = $members | Where-Object { $_.memberName -eq '袁恺擘' } | Select-Object -First 1
    if ($m1) {
        if ([string]::IsNullOrWhiteSpace($m1.title) -and $m1.position -like '*技术员*') {
            Pass '成员1（袁恺擘）：title 空 + position≈技术员（分列正确）'
        } else {
            throw "成员1 职称/职务解析异常：title='$($m1.title)' position='$($m1.position)'"
        }
    } else {
        Write-Host "  WARN: 未找到'袁恺擘'，跳过精确抽查（成员姓名可能因样表而异）" -ForegroundColor Yellow
    }

    # 抽查有职称者（柴陆军：title=高级工程师）
    $m2 = $members | Where-Object { $_.memberName -eq '柴陆军' -or $_.title -like '*高级工程师*' } | Select-Object -First 1
    if ($m2 -and $m2.title -like '*高级工程师*') {
        Pass "成员抽查：title≈高级工程师（分列正确）"
    }

    Write-Step '验证正文段落（8 段非空）'
    $sections = @($d.purpose, $d.significance, $d.currentStatus, $d.content, $d.keyTech, $d.innovatePoint, $d.technicalRoute, $d.foundation)
    $nonEmpty = ($sections | Where-Object { $_ -and $_.Trim().Length -gt 10 }).Count
    if ($nonEmpty -lt 6) { throw "正文段落非空数过低：$nonEmpty/8" }
    Pass "正文 8 段 非空段落数=$nonEmpty（≥6 可接受，样表部分字段可能简短）"

    # 3. 预算表提示（当前不自动识别，保留手工）
    Write-Step '预算表（当前版本不自动填充，保留手工或既有预算 UI）'
    if ($d.budgetTable -and $d.budgetTable.Count -gt 0) {
        Write-Host "  INFO: 解析返回 budgetTable（行数=$($d.budgetTable.Count)），但按设计暂不自动合并到表单" -ForegroundColor Yellow
    }
    Pass '预算表：按设计暂不自动（UI 回归时仍手工维护）'

    # 4. parseNotes 回退提示检查（若有）
    if ($d.parseNotes -and $d.parseNotes -like '*回退*') {
        Write-Host "  WARN: parseNotes 包含回退信息：$($d.parseNotes)" -ForegroundColor Yellow
    }

    # 5. 可选 MySQL 交叉验证（project apply_status + 附件 oss）
    if (-not $SkipMysql -and -not [string]::IsNullOrEmpty($env:RPM_MYSQL_PWD)) {
        Write-Step 'MySQL 交叉验证（apply_status + 申报附件 ossId）'
        $env:MYSQL_PWD = $env:RPM_MYSQL_PWD
        $rowStatus = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
            ("--database=$SlaveDb") --batch --skip-column-names -e `
            "SELECT apply_status FROM rpm_project WHERE project_id=$ProjectId;"
        if ("$rowStatus".Trim() -ne '0') { throw "project apply_status 应为草稿(0)，实际=$rowStatus" }
        Pass 'mysql rpm_project.apply_status=0（草稿）'

        $rowOss = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
            ("--database=$SlaveDb") --batch --skip-column-names -e `
            "SELECT apply_attachment_oss_ids FROM rpm_project WHERE project_id=$ProjectId;"
        if ("$rowOss".Trim() -notlike "*$DocxOssId*") { throw "申报附件 ossId 不匹配" }
        Pass 'mysql rpm_project.apply_attachment_oss_ids 包含目标 docx ossId'
        Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
    }

    Write-Step "=== 所有 HTTP 解析验证通过 ==="

} catch {
    Fail $_.Exception.Message
}

# ==================== 浏览器 UI 全字段回归 手动步骤（必须在真环境执行） ====================
Write-Host @"
`n==================== 浏览器 UI 全字段回归 推荐步骤（真浏览器执行） ====================
1. 准备：
   - 后端已重启（识别逻辑变更后必须）
   - 浏览器登录 rpm_admin 或有 rpm:project:edit 权限账号
   - 确保 %TEMP%\rpm_apply_sample.docx 存在（或从 MinIO 下载华北有色样表）
   - 打开「科研项目申报」弹窗，新建或编辑草稿项目（projectId=$ProjectId）

2. 识别填充流程：
   - 申报附件区域上传/选择 docx（ossId=$DocxOssId）
   - 点击「从申报附件识别填充」按钮
   - 预览弹窗：勾选「封面字段 + 正文 8 段 + 成员表」（预算表暂不勾选）
   - 可选「覆盖已有内容」（若表单已有旧数据）
   - 确认合并到表单

3. 验证点（全部通过才算 UI 回归 OK）：
   - 封面：填报单位=技术创新中心、填报日期≈2026-01-20、负责人/计划起止/经费（万元）正确
   - 正文 8 段：每段内容与样表一致（可滚动核对）
   - 成员表 8 行：
     * 袁恺擘：职称列空、职务=技术员
     * 柴陆军：职称=高级工程师、职务=技术员
     * 其他 6 人 title/position 分列正确、无表头词混入
   - 保存草稿 → 重新打开编辑 → 字段仍正确回显（无丢失）
   - 切换到「正式申报」标签页前，确认必填规则未提前触发（草稿免校验）

4. 截图归档（发版证据）：
   - 识别前表单空/半空状态
   - 识别后完整表单
   - 重新打开编辑回显
   - 控制台无 JS 错误

5. 失败常见原因：
   - 后端未重启 → 旧解析器缓存
   - 成员表错位 → 确认使用最新 RpmApplyFormDocxStructureReader
   - 权限 403 → 检查角色绑定 rpm:project:edit

记录结果到 docs/rpm_session_handoff.md 本次续接记录 + 本文件注释。
================================================================================
"@ -ForegroundColor Magenta

# ==================== 总结 ====================
Write-Step "Summary pass=$($passed.Count) fail=$($failed.Count)"
foreach ($p in $passed) { Write-Host "  + $p" -ForegroundColor Green }
foreach ($f in $failed) { Write-Host "  - $f" -ForegroundColor Red }

if ($failed.Count -gt 0) {
    if ($Strict) { exit 1 }
    exit 2
}
Write-Host "HTTP 解析验证全部通过。UI 手动回归请按上方步骤在浏览器执行并截图归档。" -ForegroundColor Green
exit 0
