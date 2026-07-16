-- ============================================================================================
-- 字典补丁：项目状态「已归档」与「已结题」一致使用 Tag 徽标展示，配色由前端 .rpm-project-status-archived 覆盖
-- 执行库：主库（sys_dict_data）
-- 幂等：可重复执行
--
-- 重要：直接 UPDATE 不会触发后端 @CacheEvict，Redis 中 sys_dict 仍为旧数据。
-- 执行本脚本后请在「系统管理 → 字典管理」点「刷新缓存」，或调用 DELETE /system/dict/type/refreshCache（需权限 system:dict:remove），
-- 或清空 Redis 中 cacheNames=sys_dict 的对应键。
-- ============================================================================================

UPDATE sys_dict_data
SET css_class = 'rpm-project-status-archived',
    list_class = 'success',
    update_time = NOW()
WHERE dict_type = 'rpm_project_status'
  AND dict_value = 'ARCHIVED';
