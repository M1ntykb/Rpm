-- Main DB: project terminate menu (menu_id 1940~1943)

INSERT IGNORE INTO sys_menu VALUES

(1940, 'Project Terminate', 1700, 13, 'terminate', 'rpm/project/terminate/index', '', 1, 0, 'C', '0', '0', 'rpm:terminate:list', 'switch-button', 103, 1, sysdate(), NULL, NULL, 'In-research project termination request');

INSERT IGNORE INTO sys_menu VALUES

(1941, 'Terminate Query', 1940, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:terminate:query', '#', 103, 1, sysdate(), NULL, NULL, '');

INSERT IGNORE INTO sys_menu VALUES

(1942, 'Terminate Add', 1940, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:terminate:add', '#', 103, 1, sysdate(), NULL, NULL, '');

INSERT IGNORE INTO sys_menu VALUES

(1943, 'Terminate Approve', 1940, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:terminate:approve', '#', 103, 1, sysdate(), NULL, NULL, '');



UPDATE sys_menu SET menu_name='项目终止申请' WHERE menu_id=1940 AND menu_name='Project Terminate';

UPDATE sys_menu SET menu_name='终止申请查询' WHERE menu_id=1941;

UPDATE sys_menu SET menu_name='终止申请提交' WHERE menu_id=1942;

UPDATE sys_menu SET menu_name='终止申请审批' WHERE menu_id=1943;

