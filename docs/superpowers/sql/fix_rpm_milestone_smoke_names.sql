-- 修正联调演示项目里程碑冒烟测试名称（从库 rpm_research_project）
-- 项目：RP2026DEM003

UPDATE rpm_project_milestone
SET milestone_name = '阶段节点-材料准备'
WHERE milestone_id = 2058797178686492673
  AND milestone_name LIKE 'MinIO%';

UPDATE rpm_project_milestone
SET milestone_name = '阶段节点-中期检查'
WHERE milestone_id = 2058805062203777026
  AND milestone_name LIKE 'MinIO%';

UPDATE rpm_project_milestone
SET milestone_name = '阶段节点-阶段验收'
WHERE milestone_id = 2058805193670041601
  AND milestone_name LIKE 'MinIO%';
