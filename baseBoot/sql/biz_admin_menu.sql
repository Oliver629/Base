-- ============================================================
-- 管理员后台「商品管理」动态菜单（MySQL 8）
-- 注意：data.sql 已同步包含此菜单，重启后端或手动执行本脚本均可生效
-- ============================================================

USE base_db;

INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, permission, sort, visible) VALUES
    (9, 0, '商品管理', 'C', '/item/manage', 'item/manage', 'GoodsFilled', 'biz:item:manage', 9, 1);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
    (1, 9);
