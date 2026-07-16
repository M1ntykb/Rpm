-- ============================================================================================
-- 侧栏菜单图标补丁：将不存在的 icon 名替换为本仓库 svg（plus-ui-ts/src/assets/icons/svg）
-- 执行库：ry_vue_5.x（或当前业务库）
-- 可重复执行
-- ============================================================================================

-- 项目管理（原 management 本地无此 svg）
UPDATE sys_menu SET icon = 'component', update_time = NOW()
WHERE menu_id = 1770 OR component = 'rpm/project/manage/index';

-- 科研经费目录
UPDATE sys_menu SET icon = 'money', update_time = NOW()
WHERE menu_id = 1850 OR (menu_name = '科研经费' AND menu_type = 'M');

-- 项目预算（原 wallet）
UPDATE sys_menu SET icon = 'money', update_time = NOW()
WHERE menu_id = 1750 OR component = 'rpm/project/budget/index';

-- 预算明细（原 tickets）
UPDATE sys_menu SET icon = 'clipboard', update_time = NOW()
WHERE menu_id = 1760 OR component = 'rpm/project/budget/item/index';

-- 预算执行（原 wallet）
UPDATE sys_menu SET icon = 'edit', update_time = NOW()
WHERE menu_id = 1730 OR component = 'rpm/project/budgetExecution/index';

-- 经费管理/看板（原 dataBoard）
UPDATE sys_menu SET icon = 'chart', update_time = NOW()
WHERE menu_id = 1830 OR component = 'rpm/project/budgetManage/index';

-- 科研成果目录
UPDATE sys_menu SET icon = 'documentation', update_time = NOW()
WHERE menu_id = 1860 OR (menu_name = '科研成果' AND menu_type = 'M');

-- 成果登记（原 medal）
UPDATE sys_menu SET icon = 'star', update_time = NOW()
WHERE menu_id = 1740 OR component = 'rpm/project/achievement/index';

-- 成果归集（若存在）
UPDATE sys_menu SET icon = 'list', update_time = NOW()
WHERE menu_id = 1840 OR component = 'rpm/project/achievementCollection/index';

-- 项目申报 / 计划 / 规则 / 里程碑等常见项（幂等补齐）
UPDATE sys_menu SET icon = 'form', update_time = NOW()
WHERE component = 'rpm/project/index' AND (icon IS NULL OR icon = '' OR icon = '#');

UPDATE sys_menu SET icon = 'date', update_time = NOW()
WHERE component LIKE 'rpm/project/milestone%' AND (icon IS NULL OR icon = '' OR icon = '#' OR icon = 'management');

UPDATE sys_menu SET icon = 'documentation', update_time = NOW()
WHERE component IN ('rpm/apply/plan/index', 'rpm/apply/rule/index')
  AND (icon IS NULL OR icon = '' OR icon = '#');
