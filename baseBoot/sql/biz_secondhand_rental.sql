-- ============================================================
-- 二手闲置与租赁平台业务表初始化脚本（MySQL 8）
-- 适用方式：在 Navicat / DBeaver / DataGrip 等图形化工具中直接一键运行
-- 重复执行安全：全部使用 CREATE TABLE IF NOT EXISTS 与 INSERT IGNORE
-- ============================================================

USE base_db;

-- 1. 商品分类表
CREATE TABLE IF NOT EXISTS biz_category (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    name        VARCHAR(64) NOT NULL COMMENT '分类名称',
    icon        VARCHAR(64) DEFAULT NULL COMMENT '图标名称（Element Plus 图标）',
    sort        INT         NOT NULL DEFAULT 0 COMMENT '排序（越小越靠前）',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常 1=删除',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商品分类表';

-- 2. 二手闲置与租赁商品表
CREATE TABLE IF NOT EXISTS biz_item (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    seller_id       BIGINT         NOT NULL COMMENT '卖家/出租方用户 id（关联 sys_user.id）',
    category_id     BIGINT         NOT NULL COMMENT '分类 id（关联 biz_category.id）',
    title           VARCHAR(120)   NOT NULL COMMENT '商品标题',
    description     TEXT           COMMENT '商品详情描述（成色、配件、租赁说明等）',
    cover_image     VARCHAR(255)   DEFAULT NULL COMMENT '封面图 URL',
    images          TEXT           COMMENT '多图 URL JSON 数组',
    trade_type      TINYINT        NOT NULL DEFAULT 1 COMMENT '交易类型：1=二手售卖 2=闲置租赁',
    price           DECIMAL(10, 2) NOT NULL COMMENT '价格（售卖总价 或 日租金）',
    deposit         DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '押金（仅租赁使用，售卖为 0）',
    original_price  DECIMAL(10, 2) DEFAULT NULL COMMENT '原价（对比省钱展示用）',
    condition_level VARCHAR(32)    DEFAULT '9成新' COMMENT '成色（全新/99新/9成新/8成新）',
    location        VARCHAR(128)   DEFAULT NULL COMMENT '交易/自提地点',
    stock           INT            NOT NULL DEFAULT 1 COMMENT '库存数量',
    view_count      INT            NOT NULL DEFAULT 0 COMMENT '浏览量',
    status          TINYINT        NOT NULL DEFAULT 1 COMMENT '状态：0=下架 1=上架(在售/可租) 2=交易中/已租出 3=已售出',
    deleted         TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常 1=删除',
    create_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_item_seller (seller_id),
    INDEX idx_item_category (category_id),
    INDEX idx_item_status_type (status, trade_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '二手闲置与租赁商品表';

-- 3. 交易与租赁订单表
CREATE TABLE IF NOT EXISTS biz_order (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    order_no        VARCHAR(64)    NOT NULL COMMENT '业务订单号',
    item_id         BIGINT         NOT NULL COMMENT '商品 id（关联 biz_item.id）',
    item_title      VARCHAR(120)   NOT NULL COMMENT '下单时商品标题快照',
    item_cover      VARCHAR(255)   DEFAULT NULL COMMENT '下单时封面图快照',
    buyer_id        BIGINT         NOT NULL COMMENT '买家/租客 id（关联 sys_user.id）',
    seller_id       BIGINT         NOT NULL COMMENT '卖家/出租方 id（关联 sys_user.id）',
    trade_type      TINYINT        NOT NULL COMMENT '1=二手售卖 2=闲置租赁',
    unit_price      DECIMAL(10, 2) NOT NULL COMMENT '成交单价（售卖价 或 日租金）',
    rent_start_date DATE           DEFAULT NULL COMMENT '租赁开始日期（售卖为 NULL）',
    rent_end_date   DATE           DEFAULT NULL COMMENT '租赁结束日期（售卖为 NULL）',
    rent_days       INT            DEFAULT NULL COMMENT '租赁天数（售卖为 NULL）',
    deposit_amount  DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '押金金额',
    total_amount    DECIMAL(10, 2) NOT NULL COMMENT '订单总金额（含押金）',
    contact_name    VARCHAR(64)    DEFAULT NULL COMMENT '联系人',
    contact_phone   VARCHAR(32)    DEFAULT NULL COMMENT '联系电话',
    remark          VARCHAR(255)   DEFAULT NULL COMMENT '订单备注/自提约定',
    status          TINYINT        NOT NULL DEFAULT 0 COMMENT '0=待确认/待付款 1=待交付/待发货 2=租赁中/待收货 3=待归还验货 4=已完成 5=已取消',
    deleted         TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常 1=删除',
    create_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    INDEX idx_order_buyer (buyer_id),
    INDEX idx_order_seller (seller_id),
    INDEX idx_order_item (item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '二手交易与租赁订单表';

-- 4. 商品收藏表
CREATE TABLE IF NOT EXISTS biz_favorite (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL COMMENT '用户 id',
    item_id     BIGINT   NOT NULL COMMENT '商品 id',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_fav_user_item (user_id, item_id),
    INDEX idx_fav_item (item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商品收藏表';

-- 5. 商品留言/咨询表
CREATE TABLE IF NOT EXISTS biz_comment (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    item_id     BIGINT       NOT NULL COMMENT '商品 id',
    user_id     BIGINT       NOT NULL COMMENT '留言用户 id',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父留言 id，0=一级留言',
    content     VARCHAR(500) NOT NULL COMMENT '留言内容',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_comment_item (item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商品留言咨询表';

-- ============================================================
-- 初始化默认数据（默认分类 + 展示用示例商品）
-- ============================================================

INSERT IGNORE INTO biz_category (id, name, icon, sort, status) VALUES
    (1, '数码电子', 'Monitor', 1, 1),
    (2, '教材书籍', 'Reading', 2, 1),
    (3, '摄影器材', 'Camera', 3, 1),
    (4, '运动户外', 'Bicycle', 4, 1),
    (5, '生活家电', 'House', 5, 1),
    (6, '其他闲置', 'Box', 6, 1);

-- 演示商品（自动绑定 user 账号；若暂未启动过后端则回退绑定 id=1）
INSERT IGNORE INTO biz_item (id, seller_id, category_id, title, description, cover_image, images, trade_type, price, deposit, original_price, condition_level, location, stock, view_count, status) VALUES
    (1, COALESCE((SELECT id FROM sys_user WHERE username = 'user' LIMIT 1), 1), 1,
     'iPad Air 5 64G 深空灰（带原装笔）',
     '大二自用学习记笔记用，全程贴膜戴壳无磕碰，电池健康度 95%，附送类纸膜和保护套。',
     NULL, '[]', 1, 2680.00, 0.00, 4399.00, '95新', '东区图书馆门口面交', 1, 42, 1),
    (2, COALESCE((SELECT id FROM sys_user WHERE username = 'user' LIMIT 1), 1), 2,
     '计算机考研 408 全套教材+历年真题（几乎全新）',
     '包含数据结构、计组、操作系统、计网四本及强化讲义，仅有少量铅笔笔记，上岸出。',
     NULL, '[]', 1, 68.00, 0.00, 198.00, '99新', '南区三食堂门口', 1, 29, 1),
    (3, COALESCE((SELECT id FROM sys_user WHERE username = 'user' LIMIT 1), 1), 3,
     '大疆 Osmo Pocket 3 口袋云台相机（日租）',
     '适合毕业照、校园活动、周末短途旅行拍 Vlog，配 128G 内存卡和续航手柄，校内当面验机交付。',
     NULL, '[]', 2, 35.00, 500.00, 3499.00, '99新', '学生活动中心一楼', 1, 67, 1),
    (4, COALESCE((SELECT id FROM sys_user WHERE username = 'user' LIMIT 1), 1), 4,
     '露营四人帐篷+天幕+折叠椅套装（周末租赁）',
     '郊游/团建高性价比装备，收纳方便，归还时简单清理沙土即可，按天计费。',
     NULL, '[]', 2, 25.00, 150.00, 699.00, '9成新', '西区体育馆北门', 2, 35, 1),
    (5, COALESCE((SELECT id FROM sys_user WHERE username = 'user' LIMIT 1), 1), 5,
     '飞利浦 27 寸 2K 显示器（Type-C 一线连）',
     '毕业搬宿舍低价出，无坏点无暗斑，支持 65W 反向给笔记本供电，看代码写论文神器。',
     NULL, '[]', 1, 790.00, 0.00, 1499.00, '9成新', '信息楼一楼大厅', 1, 51, 1);
