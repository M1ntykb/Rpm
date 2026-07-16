-- MinIO 预签名 URL 修复：domain 带 Nginx 路径前缀时签名与反代不匹配会导致 404
-- 远端 MinIO 请留空 domain，由 endpoint（172.16.17.102:9994）生成预签名 URL
UPDATE sys_oss_config
SET domain = '',
    endpoint = TRIM(BOTH '/' FROM REPLACE(REPLACE(endpoint, 'https://', ''), 'http://', '')),
    update_time = NOW()
WHERE config_key IN ('minio', 'image');

UPDATE sys_oss
SET url = CONCAT('http://172.16.17.102:9994/cxzx-project-manage/', file_name)
WHERE service = 'minio'
  AND file_name IS NOT NULL
  AND file_name <> ''
  AND (url LIKE 'http://server.nceii.cn%' OR url LIKE 'http://172.16.17.102%');

SELECT config_key, endpoint, bucket_name, domain FROM sys_oss_config WHERE config_key = 'minio';
