# 将本地 RPM 主从库结构/菜单/流程补丁同步到远程（base_hk_project_v2 + rpm_research_project）
param(
    [string]$RemoteHost = '172.16.17.102',
    [string]$RemoteUser = 'root',
    [string]$RemotePwd = $env:RPM_REMOTE_MYSQL_PWD,
    [string]$MainDb = 'base_hk_project_v2',
    [string]$SlaveDb = 'rpm_research_project',
    [string]$SqlDir = (Join-Path (Split-Path (Split-Path $PSScriptRoot -Parent) -Parent) 'script\sql'),
    [string]$Mysql = 'C:\mysql\bin\mysql.exe',
    [switch]$SlaveOnly,
    [switch]$MainOnly
)

if (-not $RemotePwd) { throw 'Set RPM_REMOTE_MYSQL_PWD before running (remote MySQL password).' }
if (-not (Test-Path $Mysql)) { $Mysql = 'mysql' }

function Invoke-RemoteSqlFile {
    param([string]$Db, [string]$File, [string]$Label)
    if (-not (Test-Path $File)) {
        Write-Host "  SKIP missing: $Label" -ForegroundColor DarkYellow
        return 'skip'
    }
    $outFile = [System.IO.Path]::GetTempFileName()
    $env:MYSQL_PWD = $RemotePwd
    $cmd = "chcp 65001>nul && `"$Mysql`" -h $RemoteHost -u $RemoteUser --default-character-set=utf8mb4 $Db < `"$File`" 2>&1"
    cmd /c $cmd | Tee-Object -FilePath $outFile | Out-Null
    $text = Get-Content $outFile -Raw -ErrorAction SilentlyContinue
    Remove-Item $outFile -Force -ErrorAction SilentlyContinue
    if ($text -match 'ERROR (?!\d+: Duplicate|1060|1061|1091)') {
        Write-Host "  FAIL $Label" -ForegroundColor Red
        Write-Host ($text.Trim()) -ForegroundColor DarkRed
        return 'fail'
    }
    if ($text -and $text.Trim()) {
        Write-Host "  OK $Label (note)" -ForegroundColor Yellow
    } else {
        Write-Host "  OK $Label" -ForegroundColor Green
    }
    return 'ok'
}

$slavePatches = @(
    'rpm_project_form_fields_patch.sql',
    'rpm_project_member_decl_fields_patch.sql',
    'rpm_project_approval_opinion_patch.sql',
    'rpm_project_status_request_flow_instance_patch.sql',
    'rpm_project_period_remind_log_module.sql',
    'rpm_milestone_progress_tracking_slave.sql',
    'rpm_epic_time_period_lines.sql',
    'rpm_project_acceptance_slave.sql',
    'rpm_project_terminate_slave.sql',
    'rpm_historical_archive_patch.sql',
    'rpm_project_change_kind_patch.sql',
    'rpm_project_change_gap_patch.sql',
    'rpm_data_scope_denorm_patch.sql',
    'rpm_project_doc_type_apply_split_patch.sql',
    'rpm_project_doc_type_design_supplement_patch.sql',
    'rpm_project_status_request_slave.sql',
    'rpm_achievement_publish_patch.sql',
    'rpm_apply_rule_form_fields_seed.sql',
    'rpm_invoice_bill_subject_patch.sql',
    'rpm_invoice_bill_fields_patch.sql',
    'rpm_plan_purpose_project_kind_slave_patch.sql',
    'rpm_project_upgrade.sql',
    'rpm_project_special_ext.sql',
    'rpm_project_member_dept_id_patch.sql',
    'rpm_budget_warn_log_module.sql',
    'rpm_approval_urge_log_module.sql',
    'rpm_user_notify_preference_module.sql',
    'rpm_milestone_dependency_module.sql'
)

$mainPatches = @(
    'rpm_project_menu_dict.sql',
    'rpm_plan_rule_menu_dict.sql',
    'rpm_milestone_menu_patch.sql',
    'rpm_budget_menu_patch.sql',
    'rpm_budget_execution_menu_patch.sql',
    'rpm_achievement_menu_patch.sql',
    'rpm_approval_menu_patch.sql',
    'rpm_menu_order_patch.sql',
    'rpm_menu_restructure_and_approval_fix.sql',
    'rpm_workflow_task_permission_patch.sql',
    'rpm_warm_flow_definitions_seed.sql',
    'rpm_warm_flow_collection_terminate_seed.sql',
    'rpm_status_request_menu_patch.sql',
    'rpm_project_change_request_menu_patch.sql',
    'rpm_project_manage_menu_patch.sql',
    'rpm_historical_archive_menu_patch.sql',
    'rpm_historical_archive_dict_patch.sql',
    'rpm_project_submit_closure_patch.sql',
    'rpm_project_submit_closure_fix_menu_id.sql',
    'rpm_progress_milestone_period_merge_menu_patch.sql',
    'rpm_project_acceptance_menu_patch.sql',
    'rpm_project_terminate_menu_patch.sql',
    'rpm_collection_submit_menu_patch.sql',
    'rpm_budget_manage_achievement_collection_menu_patch.sql',
    'rpm_collection_export_menu_patch.sql',
    'rpm_project_export_menu_patch.sql',
    'rpm_milestone_detail_menu_patch.sql',
    'rpm_project_change_hub_menu_patch.sql',
    'rpm_epic_time_timesheet_menu_patch.sql',
    'rpm_achievement_publish_menu_patch.sql',
    'rpm_sidebar_reorder_first_positions_patch.sql',
    'rpm_project_process_trace_menu_patch.sql',
    'rpm_role_permission_seed.sql',
    'rpm_role_permission_bind_patch.sql',
    'rpm_workflow_rpm_form_path_patch.sql',
    'rpm_approval_role_permission_bind_patch.sql',
    'rpm_achievement_collection_menu_role_bind_supplement.sql',
    'rpm_project_terminated_status_patch.sql',
    'rpm_phase1_role_smoke_menu_patch.sql',
    'rpm_project_category_other_patch.sql',
    'rpm_invoice_contract_menu_dict.sql',
    'rpm_sidebar_business_grouping_patch.sql',
    'rpm_upgrade_special_dict_menu_master_patch.sql',
    'rpm_project_detail_page_menu_patch.sql',
    'rpm_warm_flow_upgrade_seed.sql',
    'rpm_message_channel_perm.sql',
    'security_audit_workflow_permission_patch_20260805.sql',
    'rpm_workflow_instance_read_permission_patch.sql',
    'rpm_sidebar_menu_icon_patch.sql'
)

# 下列补丁含从库 ALTER + 主库字典：从库段在 $slavePatches 已跑；字典段需在主库执行（见 README 注释）
$mainDictFromSlavePatches = @(
    'rpm_subject_attribute_patch.sql',
    'rpm_budget_execution_type_patch.sql'
)

Write-Host "=== RPM remote DB sync -> ${RemoteHost} ===" -ForegroundColor Cyan
$stats = @{ ok = 0; fail = 0; skip = 0 }

if (-not $MainOnly) {
    Write-Host "`n-- Slave: $SlaveDb --" -ForegroundColor Cyan
    foreach ($f in $slavePatches) {
        $r = Invoke-RemoteSqlFile -Db $SlaveDb -File (Join-Path $SqlDir $f) -Label $f
        $stats[$r]++
    }
}

if (-not $SlaveOnly) {
    Write-Host "`n-- Main: $MainDb --" -ForegroundColor Cyan
    Write-Host "`n-- Main: notice/message (extract master section; must run before sidebar grouping) --" -ForegroundColor Cyan
    $noticeSrc = Join-Path $SqlDir 'rpm_notice_message_module.sql'
    if (Test-Path $noticeSrc) {
        $noticeText = Get-Content $noticeSrc -Raw -Encoding UTF8
        $idx = $noticeText.IndexOf('-- ----- 主库 字典')
        if ($idx -ge 0) {
            $noticeMaster = Join-Path $env:TEMP 'rpm_notice_message_module_master.sql'
            Set-Content -Path $noticeMaster -Value $noticeText.Substring($idx) -Encoding UTF8
            $r = Invoke-RemoteSqlFile -Db $MainDb -File $noticeMaster -Label 'rpm_notice_message_module.sql#master'
            $stats[$r]++
        } else {
            Write-Host "  SKIP notice master: marker not found" -ForegroundColor DarkYellow
            $stats['skip']++
        }
    } else {
        Write-Host "  SKIP missing: rpm_notice_message_module.sql" -ForegroundColor DarkYellow
        $stats['skip']++
    }
    foreach ($f in $mainPatches) {
        $r = Invoke-RemoteSqlFile -Db $MainDb -File (Join-Path $SqlDir $f) -Label $f
        $stats[$r]++
    }

    Write-Host "`n-- Main dict supplements (from dual-db patches) --" -ForegroundColor Cyan
    Write-Host "  NOTE: run subject_attribute + budget_execution_type dict SQL on main if slave patch logged sys_dict missing" -ForegroundColor DarkGray
    Write-Host "`n-- Main verify --" -ForegroundColor Cyan
    $env:MYSQL_PWD = $RemotePwd
    & $Mysql -h $RemoteHost -u $RemoteUser --default-character-set=utf8mb4 $MainDb -e @"
SELECT 'rpm_menu' chk, COUNT(*) cnt FROM sys_menu WHERE perms LIKE 'rpm:%' OR menu_id >= 1700;
SELECT 'rpm_flow' chk, COUNT(*) cnt FROM flow_definition WHERE flow_code LIKE 'rpm_%' AND is_publish=1;
SELECT 'rpm_roles' chk, GROUP_CONCAT(role_key) roles FROM sys_role WHERE role_id IN (2001,2002,2003);
"@
}

if (-not $MainOnly) {
    Write-Host "`n-- Slave verify --" -ForegroundColor Cyan
    $env:MYSQL_PWD = $RemotePwd
    & $Mysql -h $RemoteHost -u $RemoteUser --default-character-set=utf8mb4 $SlaveDb -e @"
SELECT 'rpm_tables' chk, COUNT(*) cnt FROM information_schema.tables WHERE table_schema='$SlaveDb' AND table_name LIKE 'rpm_%';
SELECT table_name FROM information_schema.tables WHERE table_schema='$SlaveDb' AND table_name IN ('rpm_project_acceptance','rpm_project_period_personnel','rpm_project_period_equipment','rpm_project_terminate','rpm_project_upgrade','rpm_project_open_ext','rpm_project_coop_ext');
SELECT 'project_kind' chk, COUNT(*) cnt FROM information_schema.columns WHERE table_schema='$SlaveDb' AND table_name='rpm_project' AND column_name='project_kind';
SELECT 'member_dept_id' chk, COUNT(*) cnt FROM information_schema.columns WHERE table_schema='$SlaveDb' AND table_name='rpm_project_member' AND column_name='dept_id';
"@
}

Write-Host "`nSummary: ok=$($stats.ok) fail=$($stats.fail) skip=$($stats.skip)" -ForegroundColor Cyan
if ($stats.fail -gt 0) { exit 1 }
exit 0
