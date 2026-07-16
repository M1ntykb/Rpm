-- ============================================================================================
-- 修复历史归档冒烟脚本（PowerShell 默认编码）误写的 UTF-8 乱码
-- 幂等：按 project_id 更新；无该行则无影响
-- ============================================================================================

UPDATE rpm_project
SET project_name = '冒烟-历史项目补录'
WHERE project_id = 2062060859402616834;

UPDATE rpm_project_closure
SET closure_summary   = '结题摘要（冒烟）',
    acceptance_result = '验收通过（冒烟）'
WHERE project_id = 2062060859402616834;
