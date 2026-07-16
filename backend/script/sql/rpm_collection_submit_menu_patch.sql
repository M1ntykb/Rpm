-- Main DB: collection submit menu (menu_id 1945~1948)

INSERT IGNORE INTO sys_menu VALUES

(1945, 'Collection Submit', 1700, 14, 'collectionSubmit', 'rpm/project/collectionSubmit/index', '', 1, 0, 'C', '0', '0', 'rpm:changeReq:list', 'upload', 103, 1, sysdate(), NULL, NULL, 'Budget/achievement collection approval');

INSERT IGNORE INTO sys_menu VALUES

(1946, 'Collection Query', 1945, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:changeReq:query', '#', 103, 1, sysdate(), NULL, NULL, '');

INSERT IGNORE INTO sys_menu VALUES

(1947, 'Collection Add', 1945, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:collectionSubmit:add', '#', 103, 1, sysdate(), NULL, NULL, '');

INSERT IGNORE INTO sys_menu VALUES

(1948, 'Collection Approve', 1945, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:changeReq:approve', '#', 103, 1, sysdate(), NULL, NULL, '');



UPDATE sys_menu SET menu_name='归集报批' WHERE menu_id=1945 AND menu_name='Collection Submit';

UPDATE sys_menu SET menu_name='归集报批查询' WHERE menu_id=1946;

UPDATE sys_menu SET menu_name='归集报批提交' WHERE menu_id=1947;

UPDATE sys_menu SET menu_name='归集报批审批' WHERE menu_id=1948;

