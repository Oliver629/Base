-- ============================================================
-- 二手闲置交易平台：01 建库与全量表结构（MySQL 8）
-- 新电脑 / 重建数据库：直接运行本文件（会自动重建 base_db），再运行 02_data.sql
-- ============================================================

DROP DATABASE IF EXISTS base_db;

CREATE DATABASE base_db
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE base_db;

-- ----------------------------
-- 一、系统与 RBAC 权限基础表
-- ----------------------------

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(64)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    nickname    VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像 URL',
    email       VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
    phone       VARCHAR(32)  DEFAULT NULL COMMENT '手机号',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常 1=删除',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统用户';

CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    role_name   VARCHAR(64)  NOT NULL COMMENT '角色名称',
    role_code   VARCHAR(64)  NOT NULL COMMENT '角色编码，如 ADMIN/USER',
    description VARCHAR(255) DEFAULT NULL COMMENT '角色说明',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色';

CREATE TABLE IF NOT EXISTS sys_menu (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父菜单 id，0=顶级',
    menu_name   VARCHAR(64)  NOT NULL COMMENT '菜单/权限名称',
    menu_type   VARCHAR(4)   NOT NULL DEFAULT 'C' COMMENT 'M=目录 C=菜单 F=按钮权限',
    path        VARCHAR(128) DEFAULT NULL COMMENT '前端路由路径',
    component   VARCHAR(128) DEFAULT NULL COMMENT '前端组件路径，如 system/user/index',
    icon        VARCHAR(64)  DEFAULT NULL COMMENT 'Element Plus 图标名',
    permission  VARCHAR(128) DEFAULT NULL COMMENT '权限标识，如 system:user:list',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序',
    visible     TINYINT      NOT NULL DEFAULT 1 COMMENT '1=菜单可见 0=隐藏（按钮权限）',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '菜单与权限';

CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户角色关联';

CREATE TABLE IF NOT EXISTS sys_role_menu (
    role_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, menu_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色菜单关联';

CREATE TABLE IF NOT EXISTS sys_notice (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    title        VARCHAR(200) NOT NULL COMMENT '标题',
    content      TEXT         COMMENT '内容',
    type         TINYINT      NOT NULL DEFAULT 1 COMMENT '类型：1=通知 2=公告',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1=发布 0=草稿',
    publish_time DATETIME     DEFAULT NULL COMMENT '发布时间',
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统公告表';

-- ----------------------------
-- 二、二手闲置交易业务表
-- ----------------------------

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

CREATE TABLE IF NOT EXISTS biz_item (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    seller_id       BIGINT         NOT NULL COMMENT '卖家用户 id（逻辑外键 sys_user.id）',
    category_id     BIGINT         NOT NULL COMMENT '分类 id（逻辑外键 biz_category.id）',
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

CREATE TABLE IF NOT EXISTS biz_order (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    order_no         VARCHAR(32)    NOT NULL COMMENT '业务订单号',
    item_id          BIGINT         NOT NULL COMMENT '商品 id（逻辑外键 biz_item.id）',
    item_title       VARCHAR(120)   NOT NULL COMMENT '下单时商品标题快照',
    item_cover       VARCHAR(255)   DEFAULT NULL COMMENT '下单时封面图快照',
    buyer_id         BIGINT         NOT NULL COMMENT '买家 id（逻辑外键 sys_user.id）',
    seller_id        BIGINT         NOT NULL COMMENT '卖家 id（逻辑外键 sys_user.id）',
    unit_price       DECIMAL(10, 2) NOT NULL COMMENT '成交单价快照',
    pay_amount       DECIMAL(10, 2) NOT NULL COMMENT '在线支付金额',
    total_amount     DECIMAL(10, 2) NOT NULL COMMENT '订单总金额',
    contact_name     VARCHAR(64)    DEFAULT NULL COMMENT '买家联系人',
    contact_phone    VARCHAR(32)    DEFAULT NULL COMMENT '买家联系电话',
    remark           VARCHAR(255)   DEFAULT NULL COMMENT '买家备注/自提约定',
    status           TINYINT        NOT NULL DEFAULT 0 COMMENT '0=待支付 1=待交付 2=待收货 4=已完成 5=已取消',
    pay_status       TINYINT        NOT NULL DEFAULT 0 COMMENT '0=未支付 1=已支付 2=已退款',
    pay_out_trade_no VARCHAR(64)    DEFAULT NULL COMMENT '最终发起支付的商户交易号',
    pay_trade_no     VARCHAR(64)    DEFAULT NULL COMMENT '支付宝交易号',
    pay_time         DATETIME       DEFAULT NULL COMMENT '支付成功时间',
    refund_amount    DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '已退款金额',
    refund_time      DATETIME       DEFAULT NULL COMMENT '退款时间',
    expire_time      DATETIME       NOT NULL COMMENT '支付截止时间，超时自动取消',
    deliver_time     DATETIME       DEFAULT NULL COMMENT '卖家交付时间',
    finish_time      DATETIME       DEFAULT NULL COMMENT '确认收货完成时间',
    cancel_time      DATETIME       DEFAULT NULL COMMENT '取消时间',
    cancel_reason    VARCHAR(255)   DEFAULT NULL COMMENT '取消原因',
    deleted          TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    INDEX idx_order_buyer (buyer_id, status),
    INDEX idx_order_seller (seller_id, status),
    INDEX idx_order_item (item_id),
    INDEX idx_order_expire (status, expire_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '二手闲置交易订单表';

CREATE TABLE IF NOT EXISTS biz_pay_record (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    order_id    BIGINT         NOT NULL COMMENT '订单 id',
    order_no    VARCHAR(32)    NOT NULL COMMENT '订单号',
    biz_type    VARCHAR(16)    NOT NULL COMMENT 'PAY=支付 REFUND=退款',
    channel     VARCHAR(16)    DEFAULT NULL COMMENT 'PAGE=电脑网站 WAP=手机网站',
    out_biz_no  VARCHAR(64)    NOT NULL COMMENT '商户侧单号（out_trade_no / refund_no）',
    alipay_no   VARCHAR(64)    DEFAULT NULL COMMENT '支付宝交易号 trade_no',
    amount      DECIMAL(10, 2) NOT NULL COMMENT '金额',
    status      TINYINT        NOT NULL DEFAULT 0 COMMENT '0=处理中 1=成功 2=失败/关闭',
    pay_content TEXT           COMMENT '保留扩展字段',
    notify_data TEXT           COMMENT '支付宝回调/查询原始数据',
    error_msg   VARCHAR(500)   DEFAULT NULL COMMENT '失败原因',
    create_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pay_out_biz_no (out_biz_no),
    INDEX idx_pay_order (order_id, biz_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '支付宝资金流水表';

CREATE TABLE IF NOT EXISTS biz_favorite (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL COMMENT '用户 id',
    item_id     BIGINT   NOT NULL COMMENT '商品 id',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_fav_user_item (user_id, item_id),
    INDEX idx_fav_item (item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商品收藏表';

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

CREATE TABLE IF NOT EXISTS biz_review (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    order_id       BIGINT       NOT NULL COMMENT '订单 id',
    order_no       VARCHAR(32)  NOT NULL COMMENT '订单号',
    item_id        BIGINT       NOT NULL COMMENT '商品 id',
    reviewer_id    BIGINT       NOT NULL COMMENT '评价人 id',
    target_user_id BIGINT       NOT NULL COMMENT '被评价人 id',
    reviewer_role  TINYINT      NOT NULL DEFAULT 1 COMMENT '评价方角色：1=买家评卖家 2=卖家评买家',
    rating         TINYINT      NOT NULL COMMENT '评分：1~5 星',
    content        VARCHAR(500) NOT NULL COMMENT '评价内容',
    deleted        TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_review_order_role (order_id, reviewer_role),
    INDEX idx_review_target (target_user_id, reviewer_role),
    INDEX idx_review_reviewer (reviewer_id, reviewer_role),
    INDEX idx_review_item (item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '交易评价表（支持买卖双方互评）';

CREATE TABLE IF NOT EXISTS biz_notification (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL COMMENT '接收用户 id',
    type        VARCHAR(32)  NOT NULL COMMENT '消息类型：COMMENT=留言回复 ORDER=订单动态',
    title       VARCHAR(120) NOT NULL COMMENT '消息标题',
    content     VARCHAR(500) NOT NULL COMMENT '消息内容',
    biz_id      VARCHAR(64)  DEFAULT NULL COMMENT '关联业务 id（商品 id 或订单号）',
    is_read     TINYINT      NOT NULL DEFAULT 0 COMMENT '0=未读 1=已读',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_notify_user_read (user_id, is_read, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '站内消息通知表';

CREATE TABLE IF NOT EXISTS biz_private_message (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    sender_id   BIGINT       NOT NULL COMMENT '发送方用户 id',
    receiver_id BIGINT       NOT NULL COMMENT '接收方用户 id',
    item_id     BIGINT       DEFAULT NULL COMMENT '关联商品 id（可选，从商品详情发起私信时记录）',
    content     VARCHAR(500) NOT NULL COMMENT '私信内容',
    is_read     TINYINT      NOT NULL DEFAULT 0 COMMENT '0=未读 1=已读',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_pm_pair (sender_id, receiver_id, id),
    INDEX idx_pm_receiver_read (receiver_id, is_read)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户私信表';

CREATE TABLE IF NOT EXISTS biz_wanted (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    buyer_id        BIGINT         NOT NULL COMMENT '求购发布人 id（逻辑外键 sys_user.id）',
    category_id     BIGINT         NOT NULL COMMENT '分类 id（逻辑外键 biz_category.id）',
    title           VARCHAR(120)   NOT NULL COMMENT '求购标题',
    description     TEXT           COMMENT '详细需求描述（型号、成色要求等）',
    reference_image VARCHAR(255)   DEFAULT NULL COMMENT '参考图 URL（可选）',
    expected_price  DECIMAL(10, 2) DEFAULT NULL COMMENT '心理预期价（可选，为空表示价格私聊）',
    location        VARCHAR(128)   DEFAULT NULL COMMENT '期望交接地点',
    status          TINYINT        NOT NULL DEFAULT 1 COMMENT '0=已关闭 1=求购中 2=已求到',
    view_count      INT            NOT NULL DEFAULT 0 COMMENT '浏览量',
    deleted         TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_wanted_buyer (buyer_id),
    INDEX idx_wanted_category (category_id),
    INDEX idx_wanted_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '求购需求表';

CREATE TABLE IF NOT EXISTS biz_wanted_offer (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    wanted_id   BIGINT         NOT NULL COMMENT '求购帖 id（逻辑外键 biz_wanted.id）',
    seller_id   BIGINT         NOT NULL COMMENT '响应卖家 id（逻辑外键 sys_user.id）',
    item_id     BIGINT         DEFAULT NULL COMMENT '可选：关联卖家已上架的商品 id（biz_item.id）',
    offer_price DECIMAL(10, 2) NOT NULL COMMENT '卖家报价',
    message     VARCHAR(500)   NOT NULL COMMENT '报价说明（成色、面交时间等）',
    deleted     TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_offer_wanted (wanted_id),
    INDEX idx_offer_seller (seller_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '求购响应报价表';
