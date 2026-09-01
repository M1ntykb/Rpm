-- ============================================================================================
-- 全站侧栏菜单图标精修补丁（方案 B / Lucide 风格图标体系）+ 「开放与合作」更名「其他科研项目」
-- 执行库：ry_vue_5.x（主库）
-- 可重复执行；在补丁序列中最后执行（见 rpm_remote_db_sync.ps1 $mainPatches 末尾）
--
-- 说明：
--   1) 2026-09-01 起前端补齐 9 个 Lucide 官方 svg（management/reading/dataBoard/wallet/tickets/
--      histogram/medal/switch-button/approval），且 menuIcon.ts 改为「本地文件优先、别名兜底」，
--      保留原始语义化图标名即可正确渲染；
--   2) 本补丁负责：目录更名、占位图标（#）补齐、同目录内重复图标去重、系统管理域语义化精修。
-- ============================================================================================

-- ---------- 系统管理（1）域：语义化精修 ----------
UPDATE sys_menu SET icon = 'tool',     update_time = NOW() WHERE menu_id = 106;  -- 参数设置（原 edit）
UPDATE sys_menu SET icon = 'company',  update_time = NOW() WHERE menu_id = 121;  -- 租户管理（原 list）
UPDATE sys_menu SET icon = 'shopping', update_time = NOW() WHERE menu_id = 122;  -- 租户套餐管理（原 form）
UPDATE sys_menu SET icon = 'phone',    update_time = NOW() WHERE menu_id = 123;  -- 客户端管理（原 international）
UPDATE sys_menu SET icon = 'list',     update_time = NOW() WHERE menu_id = 500;  -- 操作日志（原 form）
-- 审批管理（1781）的图标 approval 由前端新增 approval.svg（Lucide stamp）承接，无需改库

-- ---------- 目录更名：开放与合作 → 其他科研项目（含图标 peoples → category） ----------
UPDATE sys_menu SET menu_name = '其他科研项目', icon = 'category', update_time = NOW()
WHERE menu_id = 2200 OR (menu_name = '开放与合作' AND menu_type = 'M');

-- ---------- 其他科研项目（2200）子项：申报/管理去重 ----------
UPDATE sys_menu SET icon = 'international', update_time = NOW() WHERE menu_id = 2220 OR component = 'rpm/special/open/apply/index';
UPDATE sys_menu SET icon = 'company',       update_time = NOW() WHERE menu_id = 2230 OR component = 'rpm/special/coop/apply/index';
UPDATE sys_menu SET icon = 'list',          update_time = NOW() WHERE menu_id = 2240 OR component = 'rpm/special/open/manage/index';
UPDATE sys_menu SET icon = 'clipboard',     update_time = NOW() WHERE menu_id = 2250 OR component = 'rpm/special/coop/manage/index';

-- ---------- 申报立项（2100）子项 ----------
-- 申报计划：documentation → date-range（计划=日期区间）
UPDATE sys_menu SET icon = 'date-range', update_time = NOW() WHERE menu_id = 1708 OR component = 'rpm/apply/plan/index';
-- 升级申报 → 升类申报（图标 top → trending-up，Lucide 上升趋势；F 按钮级名称同步）
UPDATE sys_menu SET menu_name = '升类申报', icon = 'trending-up', update_time = NOW()
WHERE menu_id = 2210 OR component = 'rpm/project/upgrade/index';
UPDATE sys_menu SET menu_name = REPLACE(menu_name, '升级申报', '升类申报'), update_time = NOW()
WHERE parent_id = 2210 AND menu_name LIKE '%升级申报%';

-- ---------- 术语更名延伸到字典与流程定义（种子是 INSERT 系，不覆盖存量行，需显式 UPDATE） ----------
UPDATE sys_dict_type SET dict_name = '升类申报状态', remark = '科研-升类申报状态', update_time = NOW()
WHERE dict_type = 'rpm_upgrade_status' AND dict_name = '升级申报状态';

UPDATE flow_definition SET flow_name = '科研项目升类申报审批'
WHERE flow_code = 'rpm_project_upgrade' AND flow_name LIKE '%升级申报%';

-- ---------- 项目执行（2101）子项：父子同图标 / 同目录重复去重 ----------
-- 项目管理：management → monitor（与父目录「项目执行」区分）
UPDATE sys_menu SET icon = 'monitor', update_time = NOW() WHERE menu_id = 1770 OR component = 'rpm/project/manage/index';
-- 项目里程碑：date → star（里程碑语义）
UPDATE sys_menu SET icon = 'star', update_time = NOW() WHERE menu_id = 1720 OR component = 'rpm/project/milestone/index';
-- 月度阶段填报：date → time（周期性填报）
UPDATE sys_menu SET icon = 'time', update_time = NOW() WHERE menu_id = 1910 OR component = 'rpm/project/periodRecord/index';
-- 过程记录：documentation → log
UPDATE sys_menu SET icon = 'log', update_time = NOW() WHERE menu_id = 1920 OR component = 'rpm/project/processTrace/index';
-- 项目详情：占位 → eye
UPDATE sys_menu SET icon = 'eye', update_time = NOW() WHERE menu_id = 2103 OR component = 'rpm/project/manage/detail';

-- ---------- 科研经费（1850）子项 ----------
-- 预算执行：wallet → chart（与项目预算 wallet 区分）
UPDATE sys_menu SET icon = 'chart', update_time = NOW() WHERE menu_id = 1730 OR component = 'rpm/project/budgetExecution/index';
-- 账单上传：documentation → excel（账单表格）
UPDATE sys_menu SET icon = 'excel', update_time = NOW() WHERE menu_id = 1960 OR component = 'rpm/project/invoice/index';

-- ---------- 变动与验收（1930）子项 ----------
-- 字段变更：占位 → tool
UPDATE sys_menu SET icon = 'tool', update_time = NOW() WHERE menu_id = 1931 OR component = 'rpm/project/changeRequest/index';

-- ---------- 归档与消息（2102）子项 ----------
-- 历史项目归档：documentation → zip（归档=压缩包）
UPDATE sys_menu SET icon = 'zip', update_time = NOW() WHERE menu_id = 1880 OR component = 'rpm/project/historicalArchive/index';

-- ---------- 兜底：其余空图标项补 form（保持旧补丁行为） ----------
UPDATE sys_menu SET icon = 'form', update_time = NOW()
WHERE component = 'rpm/project/index' AND (icon IS NULL OR icon = '' OR icon = '#');

UPDATE sys_menu SET icon = 'date', update_time = NOW()
WHERE component LIKE 'rpm/project/milestone%' AND (icon IS NULL OR icon = '' OR icon = '#' OR icon = 'management');

UPDATE sys_menu SET icon = 'documentation', update_time = NOW()
WHERE component = 'rpm/apply/rule/index' AND (icon IS NULL OR icon = '' OR icon = '#');
