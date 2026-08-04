-- 将本机 MinIO 默认配置切换为远端 cxzx-project-manage 桶（幂等）
-- 执行：cmd /c "mysql -uroot -p123456 ry_vue_5.x < script\sql\rpm_minio_remote_config_patch.sql"
-- 改库后需重启 ruoyi-admin 或 PUT /resource/oss/config/changeStatus 刷新 Redis
--
-- 安全整改（2026-08-04）：secret_key 不再入库保存明文，执行前请先设置会话变量：
--   mysql> SET @rpm_minio_secret = '<新轮换后的 MinIO secret>';
-- （旧密钥已泄露，请先在 MinIO 服务端轮换后再执行本脚本）

UPDATE sys_oss_config
SET endpoint       = '172.16.17.102:9994',
    bucket_name    = 'cxzx-project-manage',
    access_key     = 'minio',
    secret_key     = @rpm_minio_secret,
    domain         = '',
    is_https       = 'N',
    region         = '',
    access_policy  = '1',
    remark         = 'RPM 远端 MinIO（cxzx-project-manage）',
    update_time    = NOW()
WHERE config_key IN ('minio', 'image');

-- endpoint 勿带 http:// 前缀（框架 getEndpoint() 会自动拼接，重复会导致 UnknownHostException）
UPDATE sys_oss_config
SET endpoint = TRIM(BOTH '/' FROM REPLACE(REPLACE(endpoint, 'https://', ''), 'http://', ''))
WHERE endpoint LIKE 'http://%' OR endpoint LIKE 'https://%';

-- 同步 sys_oss 中已存 URL（file_name 即对象 key，保持不变）
UPDATE sys_oss
SET url = CONCAT('http://172.16.17.102:9994/cxzx-project-manage/', file_name)
WHERE service = 'minio'
  AND file_name IS NOT NULL
  AND file_name <> ''
  AND url LIKE 'http://127.0.0.1:9000/rpm/%';
