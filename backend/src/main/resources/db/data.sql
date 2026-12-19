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
