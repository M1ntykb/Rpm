-- 修复 endpoint 误带 http:// 导致 UnknownHostException（RuoYi 会自动拼接协议头）
UPDATE sys_oss_config
SET endpoint = TRIM(BOTH '/' FROM REPLACE(REPLACE(endpoint, 'https://', ''), 'http://', ''))
WHERE endpoint LIKE 'http://%' OR endpoint LIKE 'https://%';

SELECT config_key, endpoint, bucket_name, domain, status FROM sys_oss_config WHERE config_key IN ('minio','image');
