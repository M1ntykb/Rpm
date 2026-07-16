-- RPM 菜单中文乱码（界面显示为 ?）修复脚本
-- 原因：在历史环境中用非 UTF-8 客户端执行补丁 SQL，导致 sys_menu.menu_name（及 remark）写入错误字节。
-- 使用方式（务必指定客户端字符集）：
--   mysql -u... -p... --default-character-set=utf8mb4 ry_vue_5.x < rpm_menu_chinese_utf8_repair.sql
-- 或在会话中先执行：SET NAMES utf8mb4;

SET NAMES utf8mb4;

-- 字段变更目录误填 Layout 导致整站顶栏重复（与 rpm_project_change_request_menu_patch 修正一致）
UPDATE sys_menu SET component = '' WHERE menu_id = 1930 AND IFNULL(component, '') IN ('Layout', 'layout');

-- 项目字段变更申请（rpm_project_change_request_menu_patch.sql）
UPDATE sys_menu SET menu_name = '字段变更申请', remark = '项目字段变更申请目录' WHERE menu_id = 1930;
UPDATE sys_menu SET menu_name = '字段变更申请列表', remark = '字段变更申请页面' WHERE menu_id = 1931;
UPDATE sys_menu SET menu_name = '字段变更查询', remark = '按钮' WHERE menu_id = 1932;
UPDATE sys_menu SET menu_name = '字段变更新增', remark = '按钮' WHERE menu_id = 1933;
UPDATE sys_menu SET menu_name = '字段变更审批', remark = '按钮' WHERE menu_id = 1934;

-- 项目材料（rpm_project_file_menu_main_only.sql）
UPDATE sys_menu SET menu_name = '项目材料', remark = '项目材料类型与 OSS 附件' WHERE menu_id = 1888;
UPDATE sys_menu SET menu_name = '项目材料查询', remark = '' WHERE menu_id = 1889;
UPDATE sys_menu SET menu_name = '项目材料新增', remark = '' WHERE menu_id = 1890;
UPDATE sys_menu SET menu_name = '项目材料修改', remark = '' WHERE menu_id = 1891;
UPDATE sys_menu SET menu_name = '项目材料删除', remark = '' WHERE menu_id = 1892;

-- 过程记录（rpm_process_record_menu_patch.sql）
UPDATE sys_menu SET menu_name = '过程记录', remark = '项目运行期操作时间线（只读聚合）；编辑/导出仅超级管理员' WHERE menu_id = 1920;
UPDATE sys_menu SET menu_name = '过程记录查询', remark = '' WHERE menu_id = 1921;
UPDATE sys_menu SET menu_name = '过程记录编辑', remark = '过程记录导出等管理操作，仅超级管理员' WHERE menu_id = 1922;

-- 状态变更申请（rpm_status_request_menu_patch.sql；INSERT IGNORE 不会纠正已错误数据）
UPDATE sys_menu SET menu_name = '状态变更申请', remark = '在研项目生命周期状态变更申请' WHERE menu_id = 1820;
UPDATE sys_menu SET menu_name = '状态变更查询', remark = '' WHERE menu_id = 1821;
UPDATE sys_menu SET menu_name = '状态变更提交', remark = '' WHERE menu_id = 1822;
UPDATE sys_menu SET menu_name = '状态变更审批', remark = '科研管理员审批' WHERE menu_id = 1823;
