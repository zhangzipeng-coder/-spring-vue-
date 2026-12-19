-- ============================================================
-- 拾光优选商品推荐系统 · 数据库初始化脚本（幂等）
-- 用法：mysql -u root -p < database/init.sql
-- 说明：仅创建数据库、26 张表与推荐配置 v1；演示业务数据由后端启动时自动生成（DemoDataInitializer）。
--       应用运行期建议使用仅具备 DML 权限的专用账号（见文件末尾示例）。
-- ============================================================
CREATE DATABASE IF NOT EXISTS `mall_recommend` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `mall_recommend`;

-- 拾光优选 商品推荐系统数据库结构（MySQL 8.0.26，库名 mall_recommend）
-- 约定：无物理外键；状态使用 VARCHAR 英文大写枚举；金额 DECIMAL(10,2)；时间 DATETIME(3)

CREATE TABLE IF NOT EXISTS `sys_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(32) NOT NULL,
  `password_hash` VARCHAR(100) NOT NULL,
  `nickname` VARCHAR(40) NOT NULL,
  `avatar_url` VARCHAR(255) DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `email` VARCHAR(100) DEFAULT NULL,
  `role` VARCHAR(16) NOT NULL DEFAULT 'USER',
  `status` VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  `token_version` INT NOT NULL DEFAULT 0,
  `last_login_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_username` (`username`),
  KEY `idx_sys_user_role_status` (`role`, `status`),
  KEY `idx_sys_user_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `user_preference` (
  `user_id` BIGINT NOT NULL,
  `category_ids` JSON NOT NULL,
  `min_price` DECIMAL(10,2) DEFAULT NULL,
  `max_price` DECIMAL(10,2) DEFAULT NULL,
  `tags` JSON NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `user_address` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `receiver_name` VARCHAR(40) NOT NULL,
  `phone` VARCHAR(20) NOT NULL,
  `province` VARCHAR(40) NOT NULL,
  `city` VARCHAR(40) NOT NULL,
  `district` VARCHAR(40) NOT NULL,
  `detail_address` VARCHAR(200) NOT NULL,
  `is_default` TINYINT(1) NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_user_address_user` (`user_id`, `is_default`, `updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `product_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `parent_id` BIGINT NOT NULL DEFAULT 0,
  `level` TINYINT NOT NULL DEFAULT 1,
  `name` VARCHAR(40) NOT NULL,
  `icon_url` VARCHAR(255) DEFAULT NULL,
  `sort_no` INT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted_at` DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_category_parent_sort` (`parent_id`, `sort_no`),
  KEY `idx_category_parent_name` (`parent_id`, `name`),
  KEY `idx_category_status` (`status`, `deleted_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `product` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_id` BIGINT NOT NULL,
  `name` VARCHAR(100) NOT NULL,
  `subtitle` VARCHAR(150) DEFAULT NULL,
  `brand` VARCHAR(60) DEFAULT NULL,
  `price` DECIMAL(10,2) NOT NULL,
  `original_price` DECIMAL(10,2) DEFAULT NULL,
  `stock` INT NOT NULL DEFAULT 0,
  `unit` VARCHAR(10) NOT NULL DEFAULT '件',
  `main_image` VARCHAR(255) NOT NULL,
  `images` JSON NOT NULL,
  `description` MEDIUMTEXT,
  `tags` JSON NOT NULL,
  `attributes` JSON NOT NULL,
  `search_text` VARCHAR(1000) NOT NULL DEFAULT '',
  `status` VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  `sales_count` INT NOT NULL DEFAULT 0,
  `favorite_count` INT NOT NULL DEFAULT 0,
  `review_count` INT NOT NULL DEFAULT 0,
  `rating_avg` DECIMAL(3,2) NOT NULL DEFAULT 0.00,
  `version` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted_at` DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_product_category_status` (`category_id`, `status`, `deleted_at`),
  KEY `idx_product_status_sales` (`status`, `sales_count`),
  KEY `idx_product_status_created` (`status`, `created_at`),
  KEY `idx_product_price` (`price`),
  KEY `idx_product_updated_at` (`updated_at`),
  FULLTEXT KEY `ft_product_search` (`search_text`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `cart_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `quantity` INT NOT NULL DEFAULT 1,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cart_user_product` (`user_id`, `product_id`),
  KEY `idx_cart_user_updated` (`user_id`, `updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `favorite` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_fav_user_product` (`user_id`, `product_id`),
  KEY `idx_fav_user_created` (`user_id`, `created_at`),
  KEY `idx_fav_product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `trade_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `idempotency_key` VARCHAR(64) NOT NULL,
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING_PAYMENT',
  `total_amount` DECIMAL(10,2) NOT NULL,
  `receiver_name` VARCHAR(40) NOT NULL,
  `receiver_phone` VARCHAR(20) NOT NULL,
  `receiver_address` VARCHAR(300) NOT NULL,
  `remark` VARCHAR(200) DEFAULT NULL,
  `shipping_company` VARCHAR(50) DEFAULT NULL,
  `tracking_no` VARCHAR(64) DEFAULT NULL,
  `expires_at` DATETIME(3) NOT NULL,
  `paid_at` DATETIME(3) DEFAULT NULL,
  `shipped_at` DATETIME(3) DEFAULT NULL,
  `completed_at` DATETIME(3) DEFAULT NULL,
  `cancelled_at` DATETIME(3) DEFAULT NULL,
  `cancel_reason` VARCHAR(200) DEFAULT NULL,
  `version` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  UNIQUE KEY `uk_order_user_idem` (`user_id`, `idempotency_key`),
  KEY `idx_order_user_created` (`user_id`, `created_at`),
  KEY `idx_order_status_expires` (`status`, `expires_at`),
  KEY `idx_order_paid_at` (`paid_at`),
  KEY `idx_order_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `product_name` VARCHAR(100) NOT NULL,
  `product_image` VARCHAR(255) NOT NULL,
  `category_id` BIGINT NOT NULL,
  `price` DECIMAL(10,2) NOT NULL,
  `quantity` INT NOT NULL,
  `subtotal` DECIMAL(10,2) NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order_item_order` (`order_id`),
  KEY `idx_order_item_product` (`product_id`),
  KEY `idx_order_item_category_created` (`category_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `order_status_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `from_status` VARCHAR(20) DEFAULT NULL,
  `to_status` VARCHAR(20) NOT NULL,
  `operator_type` VARCHAR(10) NOT NULL,
  `operator_id` BIGINT DEFAULT NULL,
  `remark` VARCHAR(200) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order_log_order` (`order_id`, `id`),
  KEY `idx_order_log_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `review` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `order_item_id` BIGINT NOT NULL,
  `order_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `rating` TINYINT NOT NULL,
  `content` VARCHAR(500) NOT NULL,
  `images` JSON DEFAULT NULL,
  `anonymous` TINYINT(1) NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'VISIBLE',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_order_item` (`order_item_id`),
  KEY `idx_review_product_status_created` (`product_id`, `status`, `created_at`),
  KEY `idx_review_user_created` (`user_id`, `created_at`),
  KEY `idx_review_status_created` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `user_behavior` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `event_id` VARCHAR(64) NOT NULL,
  `behavior_type` VARCHAR(16) NOT NULL,
  `product_id` BIGINT DEFAULT NULL,
  `keyword` VARCHAR(100) DEFAULT NULL,
  `scene` VARCHAR(30) DEFAULT NULL,
  `request_id` VARCHAR(64) DEFAULT NULL,
  `position` INT DEFAULT NULL,
  `dwell_ms` INT DEFAULT NULL,
  `occurred_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_behavior_event` (`event_id`),
  KEY `idx_behavior_user_type_time` (`user_id`, `behavior_type`, `occurred_at`),
  KEY `idx_behavior_product_type_time` (`product_id`, `behavior_type`, `occurred_at`),
  KEY `idx_behavior_request` (`request_id`),
  KEY `idx_behavior_type_time` (`behavior_type`, `occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `rec_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `version_no` INT NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  `weights` JSON NOT NULL,
  `behavior_weights` JSON NOT NULL,
  `params` JSON NOT NULL,
  `created_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `activated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rec_config_version` (`version_no`),
  KEY `idx_rec_config_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `rec_item_similarity` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `item_id` BIGINT NOT NULL,
  `similar_item_id` BIGINT NOT NULL,
  `itemcf_score` DECIMAL(8,6) NOT NULL DEFAULT 0.000000,
  `content_score` DECIMAL(8,6) NOT NULL DEFAULT 0.000000,
  `final_score` DECIMAL(8,6) NOT NULL,
  `rank_no` INT NOT NULL,
  `computed_at` DATETIME(3) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rec_item_similar` (`item_id`, `similar_item_id`),
  KEY `idx_rec_item_rank` (`item_id`, `rank_no`),
  KEY `idx_rec_item_computed` (`computed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `rec_item_stat` (
  `product_id` BIGINT NOT NULL,
  `view_7d` INT NOT NULL DEFAULT 0,
  `favorite_7d` INT NOT NULL DEFAULT 0,
  `cart_7d` INT NOT NULL DEFAULT 0,
  `purchase_7d` INT NOT NULL DEFAULT 0,
  `hot_score` DECIMAL(10,4) NOT NULL DEFAULT 0.0000,
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`product_id`),
  KEY `idx_rec_stat_hot` (`hot_score`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `rec_user_profile` (
  `user_id` BIGINT NOT NULL,
  `category_weights` JSON NOT NULL,
  `tag_weights` JSON NOT NULL,
  `price_band` JSON DEFAULT NULL,
  `view_count` INT NOT NULL DEFAULT 0,
  `favorite_count` INT NOT NULL DEFAULT 0,
  `cart_count` INT NOT NULL DEFAULT 0,
  `purchase_count` INT NOT NULL DEFAULT 0,
  `effective_behavior_count` INT NOT NULL DEFAULT 0,
  `profile_stage` VARCHAR(10) NOT NULL DEFAULT 'COLD',
  `last_active_at` DATETIME(3) DEFAULT NULL,
  `rebuilt_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`user_id`),
  KEY `idx_profile_stage` (`profile_stage`),
  KEY `idx_profile_last_active` (`last_active_at`),
  KEY `idx_profile_rebuilt` (`rebuilt_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `rec_exposure` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `request_id` VARCHAR(64) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `scene` VARCHAR(30) NOT NULL,
  `product_id` BIGINT NOT NULL,
  `category_id` BIGINT NOT NULL,
  `config_version` INT NOT NULL,
  `recall_sources` JSON NOT NULL,
  `score` DECIMAL(8,6) NOT NULL,
  `rank_no` INT NOT NULL,
  `reason_code` VARCHAR(30) NOT NULL,
  `viewed_at` DATETIME(3) DEFAULT NULL,
  `clicked_at` DATETIME(3) DEFAULT NULL,
  `ordered_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_exposure_request_product` (`request_id`, `product_id`),
  KEY `idx_exposure_user_created` (`user_id`, `created_at`),
  KEY `idx_exposure_scene_created` (`scene`, `created_at`),
  KEY `idx_exposure_product_created` (`product_id`, `created_at`),
  KEY `idx_exposure_viewed` (`viewed_at`),
  KEY `idx_exposure_ordered` (`ordered_at`),
  KEY `idx_exposure_user_product_clicked` (`user_id`, `product_id`, `clicked_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `rec_eval_report` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `batch_id` VARCHAR(36) NOT NULL,
  `algorithm` VARCHAR(20) NOT NULL,
  `k` INT NOT NULL DEFAULT 10,
  `params` JSON NOT NULL,
  `dataset_start` DATETIME(3) NOT NULL,
  `dataset_end` DATETIME(3) NOT NULL,
  `sample_users` INT NOT NULL,
  `precision_at_k` DECIMAL(8,6) NOT NULL,
  `recall_at_k` DECIMAL(8,6) NOT NULL,
  `ndcg_at_k` DECIMAL(8,6) NOT NULL,
  `coverage` DECIMAL(8,6) NOT NULL,
  `diversity` DECIMAL(8,6) NOT NULL,
  `created_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_rec_eval_batch` (`batch_id`),
  KEY `idx_rec_eval_created` (`created_at`),
  KEY `idx_rec_eval_algorithm` (`algorithm`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `ai_session` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `title` VARCHAR(60) NOT NULL DEFAULT '新对话',
  `context_summary` TEXT DEFAULT NULL,
  `summary_until_message_id` BIGINT DEFAULT NULL,
  `message_count` INT NOT NULL DEFAULT 0,
  `last_message_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted_at` DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_ai_session_user` (`user_id`, `deleted_at`, `last_message_at`),
  KEY `idx_ai_session_user_created` (`user_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `ai_message` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `session_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `role` VARCHAR(16) NOT NULL,
  `content` MEDIUMTEXT NOT NULL,
  `status` VARCHAR(16) NOT NULL,
  `answer_mode` VARCHAR(16) DEFAULT NULL,
  `client_message_id` VARCHAR(64) DEFAULT NULL,
  `citations` JSON DEFAULT NULL,
  `products` JSON DEFAULT NULL,
  `tool_traces` JSON DEFAULT NULL,
  `model` VARCHAR(80) DEFAULT NULL,
  `prompt_tokens` INT DEFAULT NULL,
  `completion_tokens` INT DEFAULT NULL,
  `first_token_ms` INT DEFAULT NULL,
  `latency_ms` INT DEFAULT NULL,
  `finish_reason` VARCHAR(30) DEFAULT NULL,
  `error_code` VARCHAR(40) DEFAULT NULL,
  `feedback` VARCHAR(8) DEFAULT NULL,
  `feedback_reason` VARCHAR(500) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_ai_message_session` (`session_id`, `id`),
  UNIQUE KEY `uk_ai_message_client` (`session_id`, `client_message_id`),
  KEY `idx_ai_message_user_created` (`user_id`, `created_at`),
  KEY `idx_ai_message_feedback` (`feedback`, `created_at`),
  KEY `idx_ai_message_status` (`status`, `created_at`),
  KEY `idx_ai_message_quality` (`answer_mode`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `kb_document` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(150) NOT NULL,
  `doc_type` VARCHAR(16) NOT NULL,
  `source_type` VARCHAR(16) NOT NULL,
  `source_id` BIGINT DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  `active_version_id` BIGINT DEFAULT NULL,
  `created_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted_at` DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_kb_doc_source` (`source_type`, `source_id`),
  KEY `idx_kb_doc_status_type` (`status`, `doc_type`),
  KEY `idx_kb_doc_updated` (`updated_at`),
  KEY `idx_kb_doc_deleted` (`deleted_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `kb_document_version` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `document_id` BIGINT NOT NULL,
  `version_no` INT NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
  `content` MEDIUMTEXT NOT NULL,
  `content_hash` CHAR(64) NOT NULL,
  `chunk_count` INT NOT NULL DEFAULT 0,
  `embedding_model` VARCHAR(80) DEFAULT NULL,
  `error_message` VARCHAR(500) DEFAULT NULL,
  `created_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `activated_at` DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_kb_version_doc_no` (`document_id`, `version_no`),
  KEY `idx_kb_version_doc_status` (`document_id`, `status`),
  KEY `idx_kb_version_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `kb_chunk` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `document_id` BIGINT NOT NULL,
  `version_id` BIGINT NOT NULL,
  `chunk_index` INT NOT NULL,
  `content` TEXT NOT NULL,
  `metadata` JSON NOT NULL,
  `embedding` MEDIUMBLOB NOT NULL,
  `embedding_dim` SMALLINT NOT NULL DEFAULT 1024,
  `embedding_model` VARCHAR(80) NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_kb_chunk_version_index` (`version_id`, `chunk_index`),
  KEY `idx_kb_chunk_document` (`document_id`),
  FULLTEXT KEY `ft_kb_chunk_content` (`content`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `service_ticket` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `ticket_no` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `source` VARCHAR(8) NOT NULL,
  `category` VARCHAR(16) NOT NULL,
  `subject` VARCHAR(100) NOT NULL,
  `description` TEXT NOT NULL,
  `context_snapshot` TEXT DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'OPEN',
  `ai_session_id` BIGINT DEFAULT NULL,
  `user_last_read_at` DATETIME(3) DEFAULT NULL,
  `admin_last_read_at` DATETIME(3) DEFAULT NULL,
  `last_message_at` DATETIME(3) DEFAULT NULL,
  `closed_at` DATETIME(3) DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ticket_no` (`ticket_no`),
  KEY `idx_ticket_user_updated` (`user_id`, `updated_at`),
  KEY `idx_ticket_status_updated` (`status`, `updated_at`),
  KEY `idx_ticket_source_created` (`source`, `created_at`),
  KEY `idx_ticket_session` (`ai_session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `service_ticket_message` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `ticket_id` BIGINT NOT NULL,
  `sender_type` VARCHAR(8) NOT NULL,
  `sender_id` BIGINT NOT NULL,
  `content` VARCHAR(2000) NOT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_ticket_msg_ticket` (`ticket_id`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `job_execution` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `job_type` VARCHAR(30) NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'RUNNING',
  `triggered_by` BIGINT DEFAULT NULL,
  `params` JSON DEFAULT NULL,
  `result` JSON DEFAULT NULL,
  `error_message` VARCHAR(1000) DEFAULT NULL,
  `started_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `finished_at` DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_job_type_started` (`job_type`, `started_at`),
  KEY `idx_job_status` (`status`),
  KEY `idx_job_started` (`started_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================
-- 推荐配置 v1（幂等写入）
-- ============================================================
-- 基础字典数据：推荐配置 v1（幂等写入）
INSERT IGNORE INTO `rec_config` (`version_no`, `status`, `weights`, `behavior_weights`, `params`, `created_by`, `activated_at`)
VALUES (
  1,
  'ACTIVE',
  '{"COLD":{"itemcf":0.00,"content":0.00,"preference":0.55,"hot":0.45},"SPARSE":{"itemcf":0.25,"content":0.20,"preference":0.30,"hot":0.25},"MATURE":{"itemcf":0.40,"content":0.25,"preference":0.20,"hot":0.15}}',
  '{"CLICK":1.0,"VIEW":1.5,"FAVORITE":3.0,"CART":4.0,"PURCHASE":6.0,"REVIEW":4.0}',
  '{"halfLifeDays":30,"sparseMax":9,"matureMin":10,"suppress":{"purchasedDays":30,"dislikedDays":30},"diversity":{"maxPerCategoryRatio":0.4,"maxConsecutiveSameCategory":2},"exploration":{"ratio":0.1,"newProductDays":14,"minPageSize":8},"similarity":{"topK":50,"minCooccur":2,"shrinkage":1.0,"itemcfWeight":0.6,"contentWeight":0.4}}',
  NULL,
  CURRENT_TIMESTAMP(3)
);


-- ============================================================
-- 应用专用账号示例（请替换为强密码后手动执行；应用运行期不应使用 root）
-- CREATE USER 'mall_app'@'localhost' IDENTIFIED BY '<请设置强密码>';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON mall_recommend.* TO 'mall_app'@'localhost';
-- FLUSH PRIVILEGES;
-- ============================================================
