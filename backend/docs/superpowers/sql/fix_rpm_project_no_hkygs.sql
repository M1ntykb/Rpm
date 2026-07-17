-- =============================================================================
-- 存量项目编号修正说明（华勘院口径）
-- 目标库：rpm_research_project
--
-- 推荐执行（本机已验证）：
--   python docs/superpowers/sql/fix_project_no_hkygs.py
--   （在 RuoYi-Vue-Plus-5.X 子工程根目录执行；默认连接 localhost root/123456 → rpm_research_project）
--
-- 规则摘要：
--   HKYGS + 年份4位 + - + 类别(A/B/C/O) + [Z=专项] + 流水（不补零）
--   例：HKYGS2026-C1（普通）、HKYGS2026-CZ1（专项）
--
-- 下方 SQL 仅作「按通知附件精确对齐」可选手动补丁；演示/杂乱 RP 编号请用 Python 重算流水。
-- =============================================================================

USE rpm_research_project;

-- 执行前
SELECT project_id, project_no, project_name, project_category
FROM rpm_project WHERE del_flag = '0' ORDER BY project_id;

-- 通知附件已知项目（存在同名才更新）
UPDATE rpm_project SET project_no = 'HKYGS2026-C1', update_time = NOW()
WHERE del_flag = '0' AND project_name LIKE '%刚果（金）矿山数字孪生系统构建研究%';

UPDATE rpm_project SET project_no = 'HKYGS2026-C2', update_time = NOW()
WHERE del_flag = '0' AND project_name LIKE '%光伏桩基H型钢立柱施工工艺改进与创新%';

UPDATE rpm_project SET project_no = 'HKYGS2026-C3', update_time = NOW()
WHERE del_flag = '0' AND project_name LIKE '%露天矿山开采边坡三维地质建模与稳定性分析应用%';

UPDATE rpm_project SET project_no = 'HKYGS2026-C4', update_time = NOW()
WHERE del_flag = '0' AND project_name LIKE '%高陡复杂地形条件下崩落法采矿诱发滑坡机理研究%';

UPDATE rpm_project SET project_no = 'HKYGS2026-C5', update_time = NOW()
WHERE del_flag = '0' AND project_name LIKE '%基于多模型耦合与深度学习的露天矿边坡智能预警方法研究%';

UPDATE rpm_project SET project_no = 'HKYGS2026-C6', update_time = NOW()
WHERE del_flag = '0' AND project_name LIKE '%复杂水文地质条件下超前探水与注浆治理技术研究%';

UPDATE rpm_project SET project_no = 'HKYGS2026-CZ1', update_time = NOW()
WHERE del_flag = '0' AND project_name = '科研项目管理系统';

UPDATE rpm_project SET project_no = 'HKYGS2026-CZ2', update_time = NOW()
WHERE del_flag = '0' AND project_name LIKE '%矿山多参数智能监测设备一体化升级与标准化研究%';

UPDATE rpm_project SET project_no = 'HKYGS2026-CZ3', update_time = NOW()
WHERE del_flag = '0'
  AND project_name LIKE '%全国矿山水工环自动化监测预警平台关键技术研%';

-- 执行后
SELECT project_id, project_no, project_name, project_category
FROM rpm_project WHERE del_flag = '0' ORDER BY project_no IS NULL, project_no, project_id;
