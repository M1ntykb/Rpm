# 2026-07-17 联调冒烟：登录 + 核心模块列表/权限/附件/流程
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e'
)
$ErrorActionPreference = 'Stop'
$ua = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
$fail = 0
$pass = 0

function Ok($m) { $script:pass++; Write-Host "OK  $m" -ForegroundColor Green }
function Fail($m) { $script:fail++; Write-Host "FAIL $m" -ForegroundColor Red }

function Login([string]$u, [string]$p) {
    $b = @{ clientId = $ClientId; grantType = 'password'; tenantId = '000000'; username = $u; password = $p } | ConvertTo-Json -Compress
    $r = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -Headers @{ 'User-Agent' = $ua } -ContentType 'application/json;charset=UTF-8' -Body $b -TimeoutSec 25
    if ($r.code -ne 200) { throw "login $u code=$($r.code) msg=$($r.msg)" }
    return [string]$r.data.access_token
}

function GetJson([hashtable]$h, [string]$path) {
    return Invoke-RestMethod -Uri ($BaseUrl + $path) -Headers $h -TimeoutSec 40
}

function Expect200([hashtable]$h, [string]$path, [string]$label) {
    try {
        $r = GetJson $h $path
        if ($r.code -eq 200) { Ok "$label ($path)"; return $r }
        Fail "$label ($path) code=$($r.code) msg=$($r.msg)"
        return $null
    } catch {
        Fail "$label ($path) EX=$($_.Exception.Message)"
        return $null
    }
}

# health
try {
    $ping = Invoke-WebRequest -Uri "$BaseUrl/auth/code" -Headers @{ 'User-Agent' = $ua } -TimeoutSec 10 -UseBasicParsing
    if ($ping.StatusCode -eq 200) { Ok 'auth/code reachable' } else { Fail "auth/code status=$($ping.StatusCode)" }
} catch { Fail "auth/code $($_.Exception.Message)" }

$accounts = @(
    @('admin', '123456'),
    @('rpm_specialist', '123456'),
    @('rpm_manager', '123456'),
    @('rpm_admin', '123456')
)

foreach ($pair in $accounts) {
    $user = $pair[0]; $pwd = $pair[1]
    Write-Host "`n======== $user ========" -ForegroundColor Cyan
    try {
        $tok = Login $user $pwd
        Ok "login $user"
    } catch {
        Fail "login $user $_"
        continue
    }
    $h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $ua }

    # 基础
    Expect200 $h '/system/user/getInfo' 'getInfo'
    Expect200 $h '/system/user/deptTree' 'deptTree'
    Expect200 $h '/system/menu/getRouters' 'getRouters'

    # 项目/在研
    Expect200 $h '/rpm/project/list?pageNum=1&pageSize=5' 'project.list'
    Expect200 $h '/rpm/project/milestone/list?pageNum=1&pageSize=5' 'milestone.list'
    Expect200 $h '/rpm/project/budgetExecution/list?pageNum=1&pageSize=5' 'budgetExecution.list'
    Expect200 $h '/rpm/project/achievement/list?pageNum=1&pageSize=5' 'achievement.list'
    Expect200 $h '/rpm/project/periodRecord/list?pageNum=1&pageSize=5' 'periodRecord.list'
    Expect200 $h '/rpm/project/file/list?pageNum=1&pageSize=5' 'projectFile.list'

    # 账单/合同（近期新增）
    Expect200 $h '/rpm/project/invoice/list?pageNum=1&pageSize=5' 'invoice.list'
    Expect200 $h '/rpm/project/contract/list?pageNum=1&pageSize=5' 'contract.list'

    # 申报计划 / 变更 / 状态申请
    Expect200 $h '/rpm/apply/plan/list?pageNum=1&pageSize=5' 'applyPlan.list'
    Expect200 $h '/rpm/project/changeRequest/list?pageNum=1&pageSize=5' 'changeRequest.list'
    Expect200 $h '/rpm/project/statusRequest/list?pageNum=1&pageSize=5' 'statusRequest.list'

    # 工作流（只读）
    Expect200 $h '/workflow/definition/list?pageNum=1&pageSize=5' 'workflow.definition.list'
    Expect200 $h '/workflow/task/pageByTaskWait?pageNum=1&pageSize=5' 'workflow.task.wait'

    # OSS：业务角色无 system:oss:list（仅 query/upload/download），用 listByIds+download 验附件链路
    if ($user -eq 'admin') {
        $ossList = Expect200 $h '/resource/oss/list?pageNum=1&pageSize=5' 'oss.list'
        if ($ossList -and $ossList.rows -and @($ossList.rows).Count -gt 0) {
            $script:SampleOssId = [string]$ossList.rows[0].ossId
        }
    }
    $oid = $script:SampleOssId
    if ([string]::IsNullOrWhiteSpace($oid)) {
        Fail 'oss.sample missing (admin list empty)'
    } else {
        Expect200 $h "/resource/oss/listByIds/$oid" "oss.listByIds($oid)"
        try {
            $dl = Invoke-WebRequest -Uri "$BaseUrl/resource/oss/download/$oid" -Headers $h -TimeoutSec 40 -UseBasicParsing
            if ($dl.StatusCode -eq 200 -and $dl.RawContentLength -gt 0) {
                Ok "oss.download($oid) bytes=$($dl.RawContentLength)"
            } else {
                Fail "oss.download($oid) status=$($dl.StatusCode) len=$($dl.RawContentLength)"
            }
        } catch {
            $respBody = $null
            try { $respBody = $_.ErrorDetails.Message } catch {}
            Fail "oss.download($oid) $($_.Exception.Message) $respBody"
        }
    }
}

Write-Host "`n======== SUMMARY pass=$pass fail=$fail ========" -ForegroundColor Yellow
if ($fail -gt 0) { exit 1 } else { exit 0 }
