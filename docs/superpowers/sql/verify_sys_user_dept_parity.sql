-- 用户多组织隶属一致性抽查（只读，本机/远程各执行一次）
-- 期望：q1=0, q2=0, q3 有值；SHOW CREATE TABLE 两端结构一致

SELECT 'missing_primary_row' AS check_id, COUNT(*) AS cnt
FROM sys_user u
WHERE u.dept_id IS NOT NULL
  AND IFNULL(u.del_flag, '0') = '0'
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_dept ud
    WHERE ud.user_id = u.user_id AND ud.is_primary = 'Y'
  );

SELECT 'primary_dept_mismatch' AS check_id, COUNT(*) AS cnt
FROM sys_user u
INNER JOIN sys_user_dept ud ON ud.user_id = u.user_id AND ud.is_primary = 'Y'
WHERE u.dept_id IS NOT NULL
  AND IFNULL(u.del_flag, '0') = '0'
  AND ud.dept_id <> u.dept_id;

SELECT 'multi_primary' AS check_id, COUNT(*) AS cnt
FROM (
  SELECT user_id
  FROM sys_user_dept
  WHERE is_primary = 'Y'
  GROUP BY user_id
  HAVING COUNT(*) > 1
) t;

SELECT 'user_dept_total' AS check_id, COUNT(*) AS cnt FROM sys_user_dept;
SELECT 'user_with_dept' AS check_id, COUNT(*) AS cnt
FROM sys_user
WHERE dept_id IS NOT NULL AND IFNULL(del_flag, '0') = '0';

SHOW CREATE TABLE sys_user_dept\G
