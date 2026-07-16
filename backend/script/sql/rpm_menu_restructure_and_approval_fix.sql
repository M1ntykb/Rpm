-- ============================================================================================
-- 科研菜单重组 + 审批管理挂接修复（主库 ry_vue_5.x）
-- 背景：
--   1) rpm_approval_menu_patch 与 rpm_milestone_detail_menu_patch 曾共用 menu_id=1780，
--      易导致「审批管理」子菜单挂到「里程碑详情」下，页面异常。
--   2) 顶级顺序：科研管理 → 审批管理 → 我的任务。
--   3) 科研管理下：项目管理(order=4) 位于申报规则与项目里程碑之间；「科研经费」「科研成果」为二级目录。
-- 幂等：可重复执行；已存在 path=rpmApproval 的顶级菜单时不重复插入 1900。
-- ============================================================================================

-- 顶级顺序
UPDATE sys_menu SET order_num = 2, update_time = NOW() WHERE parent_id = 0 AND menu_name = '科研管理';
UPDATE sys_menu SET order_num = 4, update_time = NOW() WHERE parent_id = 0 AND path = 'task';
UPDATE sys_menu SET order_num = 3, update_time = NOW() WHERE parent_id = 0 AND path = 'rpmApproval';

-- 顶级「审批管理」目录（无则插入 1900）
INSERT INTO sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache,
    menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark
)
SELECT
    1900, '审批管理', 0, 3, 'rpmApproval', NULL, '', 1, 0,
    'M', '0', '0', '', 'finished', 103, 1, NOW(), NULL, NULL, '科研项目申报审批（预申报/正式申报，与工作流并行）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 0 AND path = 'rpmApproval');

-- 审批页面：父级改为「顶级审批管理」
UPDATE sys_menu AS c
JOIN (SELECT menu_id FROM sys_menu WHERE parent_id = 0 AND path = 'rpmApproval' ORDER BY menu_id LIMIT 1) AS r
SET c.parent_id = r.menu_id, c.update_time = NOW()
WHERE c.component = 'rpm/approval/manage/index';

-- 审批按钮：父级改为审批页面菜单
UPDATE sys_menu AS f
JOIN (SELECT menu_id FROM sys_menu WHERE component = 'rpm/approval/manage/index' LIMIT 1) AS p
SET f.parent_id = p.menu_id, f.update_time = NOW()
WHERE f.menu_type = 'F' AND f.perms IN ('rpm:approval:query', 'rpm:approval:approve');

-- 二级目录：科研经费 / 科研成果
INSERT IGNORE INTO sys_menu VALUES
(1850, '科研经费', 1700, 8, 'funding', NULL, '', 1, 0, 'M', '0', '0', '', 'money', 103, 1, NOW(), NULL, NULL, '预算、执行与经费看板'),
(1860, '科研成果', 1700, 9, 'achv', NULL, '', 1, 0, 'M', '0', '0', '', 'documentation', 103, 1, NOW(), NULL, NULL, '成果登记与归集');

-- 预算/经费类归入「科研经费」
UPDATE sys_menu SET parent_id = 1850, update_time = NOW() WHERE menu_id IN (1750, 1760, 1730, 1830);

-- 成果类归入「科研成果」
UPDATE sys_menu SET parent_id = 1860, update_time = NOW() WHERE menu_id IN (1740, 1840);

-- 侧栏图标：父级目录使用原「预算执行」「成果登记」图标；子菜单使用原父级图标（与科研管理下其他一级子菜单一致有独立图标）
UPDATE sys_menu SET icon = 'money', update_time = NOW() WHERE menu_id = 1850 AND menu_name = '科研经费';
UPDATE sys_menu SET icon = 'wallet', update_time = NOW() WHERE menu_id = 1730 AND menu_name = '预算执行';
UPDATE sys_menu SET icon = 'documentation', update_time = NOW() WHERE menu_id = 1860 AND menu_name = '科研成果';
UPDATE sys_menu SET icon = 'medal', update_time = NOW() WHERE menu_id = 1740 AND menu_name = '成果登记';

-- 子菜单排序（科研经费下）
UPDATE sys_menu SET order_num = 1, update_time = NOW() WHERE menu_id = 1750;
UPDATE sys_menu SET order_num = 2, update_time = NOW() WHERE menu_id = 1760;
UPDATE sys_menu SET order_num = 3, update_time = NOW() WHERE menu_id = 1730;
UPDATE sys_menu SET order_num = 4, update_time = NOW() WHERE menu_id = 1830;

-- 子菜单排序（科研成果下）
UPDATE sys_menu SET order_num = 1, update_time = NOW() WHERE menu_id = 1740;
UPDATE sys_menu SET order_num = 2, update_time = NOW() WHERE menu_id = 1840;

-- 科研管理直属菜单顺序：申报 → 计划 → 规则 → 项目管理 → 里程碑 → 里程碑详情 → 状态变更 → 经费目录 → 成果目录
UPDATE sys_menu SET order_num = 1, update_time = NOW() WHERE menu_id = 1701;
UPDATE sys_menu SET order_num = 2, update_time = NOW() WHERE menu_id = 1708;
UPDATE sys_menu SET order_num = 3, update_time = NOW() WHERE menu_id = 1713;
UPDATE sys_menu SET order_num = 4, update_time = NOW() WHERE menu_id = 1770;
UPDATE sys_menu SET order_num = 5, update_time = NOW() WHERE menu_id = 1720;
UPDATE sys_menu SET order_num = 6, update_time = NOW() WHERE parent_id = 1700 AND path = 'milestoneDetail';
UPDATE sys_menu SET order_num = 7, update_time = NOW() WHERE menu_id = 1820;
UPDATE sys_menu SET order_num = 8, update_time = NOW() WHERE menu_id = 1850;
UPDATE sys_menu SET order_num = 9, update_time = NOW() WHERE menu_id = 1860;
