-- 修改 tb_products 表的 images 列为 LONGTEXT 类型，以支持存储 base64 编码的图片数据
-- 执行此脚本前请备份数据库

ALTER TABLE tb_products MODIFY COLUMN images LONGTEXT COMMENT '商品图片（base64编码或图片路径）';

