-- ============================================================
-- 二手闲置交易平台基础表初始化脚本（MySQL 8）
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

-- 2. 二手闲置商品表
CREATE TABLE IF NOT EXISTS biz_item (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    seller_id       BIGINT         NOT NULL COMMENT '卖家用户 id（关联 sys_user.id）',
    category_id     BIGINT         NOT NULL COMMENT '分类 id（关联 biz_category.id）',
    title           VARCHAR(120)   NOT NULL COMMENT '商品标题',
    description     TEXT           COMMENT '商品详情描述（成色、配件说明等）',
    cover_image     VARCHAR(255)   DEFAULT NULL COMMENT '封面图 URL',
    images          TEXT           COMMENT '多图 URL JSON 数组',
    price           DECIMAL(10, 2) NOT NULL COMMENT '售价',
    original_price  DECIMAL(10, 2) DEFAULT NULL COMMENT '原价（对比省钱展示用）',
    condition_level VARCHAR(32)    DEFAULT '9成新' COMMENT '成色（全新/99新/9成新/8成新）',
    location        VARCHAR(128)   DEFAULT NULL COMMENT '交易/自提地点',
    stock           INT            NOT NULL DEFAULT 1 COMMENT '库存数量',
    view_count      INT            NOT NULL DEFAULT 0 COMMENT '浏览量',
    status          TINYINT        NOT NULL DEFAULT 1 COMMENT '状态：0=下架 1=上架(在售) 2=交易中 3=已售出',
    deleted         TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常 1=删除',
    create_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_item_seller (seller_id),
    INDEX idx_item_category (category_id),
    INDEX idx_item_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '二手闲置商品表';

-- 3. 商品收藏表
CREATE TABLE IF NOT EXISTS biz_favorite (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL COMMENT '用户 id',
    item_id     BIGINT   NOT NULL COMMENT '商品 id',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_fav_user_item (user_id, item_id),
    INDEX idx_fav_item (item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商品收藏表';

-- 4. 商品留言/咨询表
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

INSERT IGNORE INTO biz_category (id, name, icon, sort, status) VALUES
    (1, '数码电子', 'Monitor', 1, 1),
    (2, '教材书籍', 'Reading', 2, 1),
    (3, '摄影器材', 'Camera', 3, 1),
    (4, '运动户外', 'Bicycle', 4, 1),
    (5, '生活家电', 'House', 5, 1),
    (6, '其他闲置', 'Box', 6, 1);

INSERT IGNORE INTO biz_item (id, seller_id, category_id, title, description, cover_image, images, price, original_price, condition_level, location, stock, view_count, status) VALUES
    (1, COALESCE((SELECT id FROM sys_user WHERE username = 'user' LIMIT 1), 1), 1,
     'iPad Air 5 64G 深空灰（带原装笔）',
     '大二自用学习记笔记用，全程贴膜戴壳无磕碰，电池健康度 95%，附送类纸膜和保护套。',
     NULL, '[]', 2680.00, 4399.00, '95新', '东区图书馆门口面交', 1, 42, 1),
    (2, COALESCE((SELECT id FROM sys_user WHERE username = 'user' LIMIT 1), 1), 2,
     '计算机考研 408 全套教材+历年真题（几乎全新）',
     '包含数据结构、计组、操作系统、计网四本及强化讲义，仅有少量铅笔笔记，上岸出。',
     NULL, '[]', 68.00, 198.00, '99新', '南区三食堂门口', 1, 29, 1),
    (5, COALESCE((SELECT id FROM sys_user WHERE username = 'user' LIMIT 1), 1), 5,
     '飞利浦 27 寸 2K 显示器（Type-C 一线连）',
     '毕业搬宿舍低价出，无坏点无暗斑，支持 65W 反向给笔记本供电，看代码写论文神器。',
     NULL, '[]', 790.00, 1499.00, '9成新', '信息楼一楼大厅', 1, 51, 1);
