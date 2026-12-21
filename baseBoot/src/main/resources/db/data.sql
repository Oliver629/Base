-- ============================================================
-- baseBoot 初始化数据
-- 用户账号由后端 DataInitializer 用 BCrypt 创建，避免 SQL 里硬编码哈希串。
-- 重复执行安全：全部使用 INSERT IGNORE。
-- ============================================================
USE base_db;

INSERT IGNORE INTO sys_role (id, role_name, role_code, description) VALUES
    (1, '超级管理员', 'ADMIN', '拥有全部菜单与权限'),
    (2, '普通用户', 'USER', '仅可查看首页和示例公告');

-- 可见菜单（menuType = C）
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, permission, sort, visible) VALUES
    (1, 0, '首页', 'C', '/dashboard', 'dashboard/index', 'House', '', 1, 1),
    (2, 0, '用户管理', 'C', '/system/user', 'system/user/index', 'User', 'system:user:list', 2, 1),
    (3, 0, '示例公告', 'C', '/notice', 'notice/index', 'Document', 'system:notice:list', 3, 1);

-- 按钮权限（menuType = F，visible = 0）
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, permission, sort, visible) VALUES
    (10, 2, '用户新增', 'F', '', '', '', 'system:user:add', 1, 0),
    (11, 2, '用户编辑', 'F', '', '', '', 'system:user:edit', 2, 0),
    (12, 2, '用户删除', 'F', '', '', '', 'system:user:delete', 3, 0),
    (20, 3, '公告新增', 'F', '', '', '', 'system:notice:add', 1, 0),
    (21, 3, '公告编辑', 'F', '', '', '', 'system:notice:edit', 2, 0),
    (22, 3, '公告删除', 'F', '', '', '', 'system:notice:delete', 3, 0);

-- ADMIN 拥有全部；USER 只有首页 + 公告列表，用来演示 RBAC 差异
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
    (1, 1), (1, 2), (1, 3), (1, 10), (1, 11), (1, 12), (1, 20), (1, 21), (1, 22),
    (2, 1), (2, 3);

-- 商品分类 & 闲置/租赁商品菜单
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, permission, sort, visible) VALUES
    (4, 0, '闲置市场', 'C', '/item', 'item/index', 'Goods', '', 4, 1),
    (5, 0, '我的发布', 'C', '/item/my', 'item/my', 'Sell', '', 5, 1),
    (6, 0, '分类管理', 'C', '/category', 'category/index', 'Grid', 'system:category:list', 6, 1),
    (9, 0, '商品管理', 'C', '/item/manage', 'item/manage', 'GoodsFilled', 'biz:item:manage', 9, 1);

-- 分类管理 & 商品管理按钮权限（仅 ADMIN 下发，普通用户看不到分类管理菜单）
INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, permission, sort, visible) VALUES
    (30, 6, '分类新增', 'F', '', '', '', 'system:category:add', 1, 0),
    (31, 6, '分类编辑', 'F', '', '', '', 'system:category:edit', 2, 0),
    (32, 6, '分类删除', 'F', '', '', '', 'system:category:delete', 3, 0),
    (40, 4, '商品管理(管理员)', 'F', '', '', '', 'biz:item:manage', 1, 0);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
    (1, 4), (1, 5), (1, 6), (1, 9), (1, 30), (1, 31), (1, 32), (1, 40),
    (2, 4), (2, 5);

-- 示例数据
INSERT IGNORE INTO sys_notice (id, title, content, type, status, publish_time) VALUES
    (1, '欢迎使用 baseBoot 基准项目',
     '这是一个用于毕业设计二次开发的通用底座。管理员可以看到「用户管理」，普通用户只能看到「首页」和「示例公告」。',
     1, 1, NOW());
