-- 为 tb_after_sales 表添加 item_id 字段
-- 用于标识售后申请对应的订单项（商品）
-- 如果字段已存在，此脚本会报错，可以忽略

ALTER TABLE tb_after_sales 
ADD COLUMN item_id BIGINT DEFAULT NULL COMMENT '订单项ID' AFTER engineer_notes;

-- 添加索引以提高查询性能
CREATE INDEX idx_item_id ON tb_after_sales(item_id);




