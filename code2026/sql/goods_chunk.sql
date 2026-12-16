-- 商品语义检索切片表（RAG 用）
CREATE TABLE IF NOT EXISTS `goods_chunk` (
                                             `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                             `goods_id` int NOT NULL COMMENT '商品ID',
                                             `chunk_seq` int NOT NULL DEFAULT '0' COMMENT '商品内切片序号，从 0 开始',
                                             `content` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '进 embedding 的文本（名称 + 简介）',
    `model` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '生成向量的模型标识（bge-m3），换模型要全量重建',
    `embedding` json NOT NULL COMMENT '向量（bge-m3 为 1024 维 float 数组）',
    `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_goods_seq` (`goods_id`,`chunk_seq`),
    KEY `idx_goods` (`goods_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品语义检索切片';
