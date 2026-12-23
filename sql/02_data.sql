-- ============================================================
-- 二手闲置交易平台：02 初始化演示数据（MySQL 8）
-- 说明：请在执行完 01_schema.sql 后运行本文件
-- 所有预设测试账号密码统一为：123456
--   管理员：admin
--   普通用户：user1@ahu.edu.cn、user2@ahu.edu.cn、user3@ahu.edu.cn
-- 重复执行安全：全部使用 INSERT IGNORE
-- ============================================================

USE base_db;

-- ----------------------------
-- 一、角色与菜单权限
-- ----------------------------

INSERT IGNORE INTO sys_role (id, role_name, role_code, description) VALUES
    (1, '超级管理员', 'ADMIN', '拥有全部后台管理与前台交易权限'),
    (2, '普通用户', 'USER', '可浏览广场、发布闲置、下单支付、收藏与留言');

INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, permission, sort, visible) VALUES
    (1, 0, '首页', 'C', '/dashboard', 'dashboard/index', 'House', '', 1, 1),
    (2, 0, '用户管理', 'C', '/system/user', 'system/user/index', 'User', 'system:user:list', 2, 1),
    (3, 0, '示例公告', 'C', '/notice', 'notice/index', 'Document', 'system:notice:list', 3, 1),
    (4, 0, '闲置市场', 'C', '/item', 'item/index', 'Goods', '', 4, 1),
    (5, 0, '我的发布', 'C', '/item/my', 'item/my', 'Sell', '', 5, 1),
    (6, 0, '分类管理', 'C', '/category', 'category/index', 'Grid', 'system:category:list', 6, 1),
    (7, 0, '我的订单', 'C', '/order/my', 'order/my', 'Tickets', '', 7, 1),
    (8, 0, '订单管理', 'C', '/order/manage', 'order/manage', 'List', 'biz:order:manage', 8, 1),
    (9, 0, '商品管理', 'C', '/item/manage', 'item/manage', 'GoodsFilled', 'biz:item:manage', 9, 1),
    (10, 0, '求购管理', 'C', '/wanted/manage', 'wanted/manage', 'ChatDotSquare', 'biz:wanted:manage', 10, 1);

INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, permission, sort, visible) VALUES
    (10, 2, '用户新增', 'F', '', '', '', 'system:user:add', 1, 0),
    (11, 2, '用户编辑', 'F', '', '', '', 'system:user:edit', 2, 0),
    (12, 2, '用户删除', 'F', '', '', '', 'system:user:delete', 3, 0),
    (20, 3, '公告新增', 'F', '', '', '', 'system:notice:add', 1, 0),
    (21, 3, '公告编辑', 'F', '', '', '', 'system:notice:edit', 2, 0),
    (22, 3, '公告删除', 'F', '', '', '', 'system:notice:delete', 3, 0),
    (30, 6, '分类新增', 'F', '', '', '', 'system:category:add', 1, 0),
    (31, 6, '分类编辑', 'F', '', '', '', 'system:category:edit', 2, 0),
    (32, 6, '分类删除', 'F', '', '', '', 'system:category:delete', 3, 0),
    (40, 4, '商品管理(管理员)', 'F', '', '', '', 'biz:item:manage', 1, 0);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
    (1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9), (1, 10),
    (1, 10), (1, 11), (1, 12), (1, 20), (1, 21), (1, 22), (1, 30), (1, 31), (1, 32), (1, 40),
    (2, 1), (2, 3), (2, 4), (2, 5), (2, 7);

-- ----------------------------
-- 二、用户数据（密码统一为 123456）
-- ----------------------------

INSERT IGNORE INTO sys_user (id, username, password, nickname, avatar, email, phone, status) VALUES
    (1, 'admin', '$2a$10$YjZ3pewmTf6wkjIhG9RuyeQ53tgTDasZ7ZglRNfX7XqqkZI8GjDiy', '系统管理员', NULL, 'admin@ahu.edu.cn', '13800000000', 1),
    (2, 'user1@ahu.edu.cn', '$2a$10$uSkm6ZGM.twtWAuHdLIRkO6rb9BzYehchDe/srfjBYO9JLJmxTOG2', '张同学', NULL, 'user1@ahu.edu.cn', '13800000001', 1),
    (3, 'user2@ahu.edu.cn', '$2a$10$uSkm6ZGM.twtWAuHdLIRkO6rb9BzYehchDe/srfjBYO9JLJmxTOG2', '李同学', NULL, 'user2@ahu.edu.cn', '13800000002', 1),
    (4, 'user3@ahu.edu.cn', '$2a$10$uSkm6ZGM.twtWAuHdLIRkO6rb9BzYehchDe/srfjBYO9JLJmxTOG2', '王同学', NULL, 'user3@ahu.edu.cn', '13800000003', 1);

INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES
    (1, 1),
    (2, 2),
    (3, 2),
    (4, 2);

-- ----------------------------
-- 三、系统公告
-- ----------------------------

INSERT IGNORE INTO sys_notice (id, title, content, type, status, publish_time) VALUES
    (1, '欢迎来到校园二手闲置交易平台',
     '支持发布闲置好物、在线浏览筛选、支付宝沙箱担保下单及买卖双方留言互动。请大家校内当面验货，安全交易。',
     1, 1, NOW());

-- ----------------------------
-- 四、商品分类与二手闲置商品
-- ----------------------------

INSERT IGNORE INTO biz_category (id, name, icon, sort, status) VALUES
    (1, '数码电子', 'Monitor', 1, 1),
    (2, '教材书籍', 'Reading', 2, 1),
    (3, '摄影器材', 'Camera', 3, 1),
    (4, '运动户外', 'Bicycle', 4, 1),
    (5, '生活家电', 'House', 5, 1),
    (6, '其他闲置', 'Box', 6, 1);

INSERT IGNORE INTO biz_item (id, seller_id, category_id, title, description, cover_image, images, price, original_price, condition_level, location, stock, view_count, status) VALUES
    (1, 2, 1,
     'iPad Air 5 64G 深空灰（带原装笔）',
     '大二自用学习记笔记用，全程贴膜戴壳无磕碰，电池健康度 95%，附送类纸膜和保护套。',
     NULL, '[]', 2680.00, 4399.00, '95新', '东区图书馆门口面交', 1, 42, 1),
    (2, 2, 2,
     '计算机考研 408 全套教材+历年真题（几乎全新）',
     '包含数据结构、计组、操作系统、计网四本及强化讲义，仅有少量铅笔笔记，上岸出。',
     NULL, '[]', 68.00, 198.00, '99新', '南区三食堂门口', 1, 29, 1),
    (3, 3, 3,
     '富士 X-S10 微单相机套机（15-45 镜头）',
     '平时只用来拍校园风景，快门数不到 3000，无拆无修，带两块原装电池和相机包。',
     NULL, '[]', 4980.00, 6999.00, '95新', '学生活动中心一楼', 1, 67, 1),
    (4, 3, 4,
     '迪卡侬山地自行车 26 寸 21 速变速',
     '平时宿舍去教学楼代步用，刹车灵敏、胎压充足，毕业带不走低价出，送车锁和打气筒。',
     NULL, '[]', 450.00, 999.00, '9成新', '西区体育馆北门', 1, 35, 1),
    (5, 4, 5,
     '飞利浦 27 寸 2K 显示器（Type-C 一线连）',
     '毕业搬宿舍低价出，无坏点无暗斑，支持 65W 反向给笔记本供电，看代码写论文神器。',
     NULL, '[]', 790.00, 1499.00, '9成新', '信息楼一楼大厅', 1, 51, 1),
    (6, 4, 1,
     '罗技 MX Master 3S 无线办公鼠标（静谧黑）',
     '买来仅拆封试用了几天，手感极佳且静音，盒说配件全在。',
     NULL, '[]', 360.00, 599.00, '99新', '北区菜鸟驿站门口', 0, 88, 3);

-- ----------------------------
-- 五、演示订单与支付流水（供后台统计看板与我的订单展示）
-- ----------------------------

INSERT IGNORE INTO biz_order (
    id, order_no, item_id, item_title, item_cover, buyer_id, seller_id,
    unit_price, pay_amount, total_amount, contact_name, contact_phone, remark,
    status, pay_status, pay_out_trade_no, pay_trade_no, pay_time, refund_amount,
    expire_time, deliver_time, finish_time, create_time
) VALUES
    (1, 'ORD202612201000001001', 6, '罗技 MX Master 3S 无线办公鼠标（静谧黑）', NULL, 2, 4,
     360.00, 360.00, 360.00, '张同学', '13800000001', '信息楼门口自提',
     4, 1, 'PAYORD202612201000001001', '202612202200140001', DATE_SUB(NOW(), INTERVAL 1 DAY), 0.00,
     DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 20 HOUR), DATE_SUB(NOW(), INTERVAL 18 HOUR),
     DATE_SUB(NOW(), INTERVAL 1 DAY));

INSERT IGNORE INTO biz_pay_record (
    id, order_id, order_no, biz_type, channel, out_biz_no, alipay_no, amount, status
) VALUES
    (1, 1, 'ORD202612201000001001', 'PAY', 'PAGE', 'PAYORD202612201000001001', '202612202200140001', 360.00, 1);

-- ----------------------------
-- 六、演示收藏（user1/2/3 收藏他人商品）
-- ----------------------------

INSERT IGNORE INTO biz_favorite (id, user_id, item_id) VALUES
    (1, 2, 3),
    (2, 2, 5),
    (3, 3, 1),
    (4, 4, 2);

-- ----------------------------
-- 七、演示留言与卖家回复（二级树形问答）
-- ----------------------------

INSERT IGNORE INTO biz_comment (id, item_id, user_id, parent_id, content) VALUES
    (1, 1, 3, 0, '请问电池循环次数大概多少呀，支持现场验机吗？'),
    (2, 1, 2, 1, '大概 180 次左右，东区图书馆门口当面随便验机~'),
    (3, 1, 4, 0, '原装笔是一起打包 2680 吗？'),
    (4, 1, 2, 3, '是的，笔和保护套类纸膜全套一起出。'),
    (5, 3, 2, 0, '快门数好低！这周末方便去活动中心看下成色吗？'),
    (6, 3, 3, 5, '可以的，周六下午两点后都在，下单或私信约时间就行。');

-- ----------------------------
-- 八、演示交易评价与站内消息通知
-- ----------------------------

INSERT IGNORE INTO biz_review (id, order_id, order_no, item_id, reviewer_id, target_user_id, reviewer_role, rating, content) VALUES
    (1, 1, 'ORD202612201000001001', 6, 2, 4, 1, 5, '鼠标几乎全新，同学人很爽快，当面验货一切正常！'),
    (2, 1, 'ORD202612201000001001', 6, 4, 2, 2, 5, '买家按时在约定地点取货，确认收货也很痛快，推荐交易！');

INSERT IGNORE INTO biz_notification (id, user_id, type, title, content, biz_id, is_read) VALUES
    (1, 2, 'COMMENT', '收到新的商品留言回复', '李同学回复了你在「iPad Air 5 64G 深空灰」下的提问', '1', 0),
    (2, 4, 'ORDER', '收到一条新的交易评价', '张同学对订单 ORD202612201000001001 给出了 5 星好评', 'ORD202612201000001001', 0);

-- ----------------------------
-- 九、演示私信数据（含已回复对话 & 对方未回复限发1条状态）
-- ----------------------------

INSERT IGNORE INTO biz_private_message (id, sender_id, receiver_id, item_id, content, is_read) VALUES
    (1, 3, 2, 1, '同学你好，请问 iPad Air 5 最低能多少出呀？', 1),
    (2, 2, 3, 1, '你好，2600 诚心要的话今晚图书馆门口可以直接带走。', 0),
    (3, 4, 2, 2, '你好，408 全套教材还在吗？我想全收。', 0);

-- ----------------------------
-- 十、演示求购广场与卖家报价响应数据
-- ----------------------------

INSERT IGNORE INTO biz_wanted (id, buyer_id, category_id, title, description, expected_price, location, status, view_count) VALUES
    (1, 3, 2,
     '求购高数（同济第七版）上下册+习题全解',
     '大一新生求购，希望书页整洁无大面积涂画，带习题全解更好，校内当面拿。',
     35.00, '笃行楼或三食堂门口', 1, 34),
    (2, 4, 1,
     '求购一台成色较好的蓝牙降噪耳机（索尼/Bose/AirPods均可）',
     '图书馆自习用，要求续航正常、无明显划痕，带充电盒，心理预期 750 元左右。',
     750.00, '东区图书馆一楼', 1, 52),
    (3, 2, 4,
     '求购羽毛球拍一对（适合新手双打）',
     '和室友周末体育馆打球用，预算 150 元左右，带球包更好。',
     150.00, '西区体育馆', 1, 19);

INSERT IGNORE INTO biz_wanted_offer (id, wanted_id, seller_id, item_id, offer_price, message) VALUES
    (1, 1, 2, NULL, 38.00, '我手里有一套九成新同济七版上下册，几乎没写过字，38 元可出，明天中午三食堂门口拿。'),
    (2, 2, 2, 1, 880.00, '我这也有一套学习自用电子设备，虽然不是耳机但成色超新，欢迎顺便看下我的主页商品。');
