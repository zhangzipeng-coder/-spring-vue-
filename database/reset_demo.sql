-- ============================================================
-- 演示环境数据重置脚本（仅用于演示环境，会清空全部业务数据并按默认值重建推荐配置）
-- 说明：
--   1) 后端启动时若 DEMO_RESET=true（app.demo.reset=true）会自动执行本脚本并重新生成演示数据；
--   2) 也可手动执行 database/reset_demo.sql（等同本文件）后重启后端完成重建；
--   3) 重建后的演示数据以启动时刻为基准生成最近 45 天的时间，并自动触发推荐离线计算与评测任务。
-- ============================================================
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE `sys_user`;
TRUNCATE TABLE `user_preference`;
TRUNCATE TABLE `user_address`;
TRUNCATE TABLE `product_category`;
TRUNCATE TABLE `product`;
TRUNCATE TABLE `cart_item`;
TRUNCATE TABLE `favorite`;
TRUNCATE TABLE `trade_order`;
TRUNCATE TABLE `order_item`;
TRUNCATE TABLE `order_status_log`;
TRUNCATE TABLE `review`;
TRUNCATE TABLE `user_behavior`;
TRUNCATE TABLE `rec_config`;
TRUNCATE TABLE `rec_item_similarity`;
TRUNCATE TABLE `rec_item_stat`;
TRUNCATE TABLE `rec_user_profile`;
TRUNCATE TABLE `rec_exposure`;
TRUNCATE TABLE `rec_eval_report`;
TRUNCATE TABLE `ai_session`;
TRUNCATE TABLE `ai_message`;
TRUNCATE TABLE `kb_document`;
TRUNCATE TABLE `kb_document_version`;
TRUNCATE TABLE `kb_chunk`;
TRUNCATE TABLE `service_ticket`;
TRUNCATE TABLE `service_ticket_message`;
TRUNCATE TABLE `job_execution`;

SET FOREIGN_KEY_CHECKS = 1;

-- 重新写入推荐配置 v1（与 db/data.sql 保持一致；幂等）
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
