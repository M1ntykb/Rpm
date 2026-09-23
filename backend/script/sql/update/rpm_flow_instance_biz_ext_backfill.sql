-- 存量科研流程实例回填主题/编号（主库 ry_vue_5.x）
-- 用实例变量 projectName + 定义中文名拼 business_title；时间戳编号改为 KY-日期-实例后缀

INSERT INTO flow_instance_biz_ext (instance_id, business_id, business_code, business_title, create_time)
SELECT fi.id,
       fi.business_id,
       CONCAT('KY-', DATE_FORMAT(IFNULL(fi.create_time, NOW()), '%Y%m%d'), '-', RIGHT(fi.id, 4)),
       TRIM(BOTH ' · ' FROM CONCAT(
           IFNULL(JSON_UNQUOTE(JSON_EXTRACT(fi.variable, '$.projectName')), ''),
           ' · ',
           IFNULL(fd.flow_name, '')
       )),
       NOW()
FROM flow_instance fi
         JOIN flow_definition fd ON fd.id = fi.definition_id
WHERE fd.flow_code LIKE 'rpm_%'
  AND NOT EXISTS (SELECT 1 FROM flow_instance_biz_ext ext WHERE ext.instance_id = fi.id);

UPDATE flow_instance_biz_ext ext
    JOIN flow_instance fi ON fi.id = ext.instance_id
    JOIN flow_definition fd ON fd.id = fi.definition_id
SET ext.business_title = TRIM(BOTH ' · ' FROM CONCAT(
        IFNULL(JSON_UNQUOTE(JSON_EXTRACT(fi.variable, '$.projectName')), ''),
        ' · ',
        IFNULL(fd.flow_name, '')
    )),
    ext.business_code  = CASE
                             WHEN ext.business_code IS NULL
                                 OR ext.business_code = ''
                                 OR ext.business_code REGEXP '^[0-9]{12,}$'
                                 THEN CONCAT('KY-', DATE_FORMAT(IFNULL(fi.create_time, NOW()), '%Y%m%d'), '-', RIGHT(fi.id, 4))
                             ELSE ext.business_code
        END
WHERE fd.flow_code LIKE 'rpm_%'
  AND (
    ext.business_title IS NULL
        OR ext.business_title = ''
        OR ext.business_code IS NULL
        OR ext.business_code = ''
        OR ext.business_code REGEXP '^[0-9]{12,}$'
    );
