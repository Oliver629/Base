-- ============================================================
-- 订单 + 支付宝支付 表结构（纯二手闲置交易版，MySQL 8）
-- 使用方式：在图形化工具中一键运行
-- ============================================================

USE base_db;

DROP TABLE IF EXISTS biz_order;

CREATE TABLE biz_order (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    order_no          VARCHAR(32)    NOT NULL COMMENT '业务订单号',
    item_id           BIGINT         NOT NULL COMMENT '商品 id（逻辑外键 biz_item.id）',
    item_title        VARCHAR(120)   NOT NULL COMMENT '下单时商品标题快照',
    item_cover        VARCHAR(255)   DEFAULT NULL COMMENT '下单时封面图快照',
    buyer_id          BIGINT         NOT NULL COMMENT '买家 id（逻辑外键 sys_user.id）',
    seller_id         BIGINT         NOT NULL COMMENT '卖家 id（逻辑外键 sys_user.id）',

    -- 金额
    unit_price        DECIMAL(10, 2) NOT NULL COMMENT '成交单价快照',
    pay_amount        DECIMAL(10, 2) NOT NULL COMMENT '在线支付金额',
    total_amount      DECIMAL(10, 2) NOT NULL COMMENT '订单总金额',

    -- 联系信息
    contact_name      VARCHAR(64)    DEFAULT NULL COMMENT '买家联系人',
    contact_phone     VARCHAR(32)    DEFAULT NULL COMMENT '买家联系电话',
    remark            VARCHAR(255)   DEFAULT NULL COMMENT '买家备注/自提约定',

    -- 订单主状态
    status            TINYINT        NOT NULL DEFAULT 0 COMMENT '0=待支付 1=待交付 2=待收货 4=已完成 5=已取消',

    -- 在线支付
    pay_status        TINYINT        NOT NULL DEFAULT 0 COMMENT '0=未支付 1=已支付 2=已退款',
    pay_out_trade_no  VARCHAR(64)    DEFAULT NULL COMMENT '最终成功支付的商户交易号',
    pay_trade_no      VARCHAR(64)    DEFAULT NULL COMMENT '支付宝交易号',
    pay_time          DATETIME       DEFAULT NULL COMMENT '支付成功时间',
    refund_amount     DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '已退款金额',
    refund_time       DATETIME       DEFAULT NULL COMMENT '退款时间',

    -- 流程时间点
    expire_time       DATETIME       NOT NULL COMMENT '支付截止时间，超时自动取消',
    deliver_time      DATETIME       DEFAULT NULL COMMENT '卖家交付时间',
    finish_time       DATETIME       DEFAULT NULL COMMENT '确认收货完成时间',
    cancel_time       DATETIME       DEFAULT NULL COMMENT '取消时间',
    cancel_reason     VARCHAR(255)   DEFAULT NULL COMMENT '取消原因',

    deleted           TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    INDEX idx_order_buyer (buyer_id, status),
    INDEX idx_order_seller (seller_id, status),
    INDEX idx_order_item (item_id),
    INDEX idx_order_expire (status, expire_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '二手闲置交易订单表';

CREATE TABLE IF NOT EXISTS biz_pay_record (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    order_id     BIGINT         NOT NULL COMMENT '订单 id',
    order_no     VARCHAR(32)    NOT NULL COMMENT '订单号',
    biz_type     VARCHAR(16)    NOT NULL COMMENT 'PAY=支付 REFUND=退款',
    channel      VARCHAR(16)    DEFAULT NULL COMMENT 'PAGE=电脑网站 WAP=手机网站',
    out_biz_no   VARCHAR(64)    NOT NULL COMMENT '商户侧单号（out_trade_no / refund_no）',
    alipay_no    VARCHAR(64)    DEFAULT NULL COMMENT '支付宝交易号 trade_no',
    amount       DECIMAL(10, 2) NOT NULL COMMENT '金额',
    status       TINYINT        NOT NULL DEFAULT 0 COMMENT '0=处理中 1=成功 2=失败/关闭',
    pay_content  TEXT           COMMENT '保留扩展字段',
    notify_data  TEXT           COMMENT '支付宝回调/查询原始数据',
    error_msg    VARCHAR(500)   DEFAULT NULL COMMENT '失败原因',
    create_time  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pay_out_biz_no (out_biz_no),
    INDEX idx_pay_order (order_id, biz_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '支付宝资金流水表';

INSERT IGNORE INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, permission, sort, visible) VALUES
    (7, 0, '我的订单', 'C', '/order/my', 'order/my', 'Tickets', '', 7, 1),
    (8, 0, '订单管理', 'C', '/order/manage', 'order/manage', 'List', 'biz:order:manage', 8, 1);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
    (1, 7), (1, 8),
    (2, 7);
