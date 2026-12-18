-- ============================================================
-- 清理历史数据库中的租赁与押金字段（MySQL 8）
-- 如果你之前已经建过旧表并有商品数据，运行此脚本可保留商品表并清掉租赁字段；
-- 订单表将重建为纯二手交易结构。
-- ============================================================

USE base_db;

-- 1. 移除 biz_item 里的租赁与押金字段（若不存在则忽略）
DROP PROCEDURE IF EXISTS drop_rental_cols;
DELIMITER $$
CREATE PROCEDURE drop_rental_cols()
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='base_db' AND TABLE_NAME='biz_item' AND COLUMN_NAME='trade_type') THEN
        ALTER TABLE biz_item DROP COLUMN trade_type;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='base_db' AND TABLE_NAME='biz_item' AND COLUMN_NAME='deposit') THEN
        ALTER TABLE biz_item DROP COLUMN deposit;
    END IF;
END$$
DELIMITER ;
CALL drop_rental_cols();
DROP PROCEDURE IF EXISTS drop_rental_cols;

-- 2. 将原 2 条示例租赁商品转为逻辑删除（可按需保留或删除）
UPDATE biz_item SET deleted = 1 WHERE id IN (3, 4);
