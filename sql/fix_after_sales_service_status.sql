-- 修复 tb_after_sales 表的 service_status 字段长度
-- 问题：service_status 字段长度不足以存储 'pending'、'processing'、'completed'、'cancelled' 等值
-- 解决：将 service_status 字段改为 VARCHAR(20) 或更大的长度

ALTER TABLE tb_after_sales MODIFY COLUMN service_status VARCHAR(20) DEFAULT NULL COMMENT '售后状态';

-- 同时确保 service_type 字段也有足够的长度
ALTER TABLE tb_after_sales MODIFY COLUMN service_type VARCHAR(20) DEFAULT NULL COMMENT '服务类型';












