package com.shiguang.mall.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record RegisterReq(
            @NotBlank(message = "用户名不能为空") @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{3,19}$", message = "用户名需为 4-20 位字母、数字或下划线且以字母开头") String username,
            @NotBlank(message = "密码不能为空") @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,32}$", message = "密码需为 8-32 位且同时包含字母和数字") String password,
            @Size(min = 2, max = 20, message = "昵称长度需为 2-20 个字符") String nickname) {}

    public record LoginReq(@NotBlank(message = "用户名不能为空") String username,
                           @NotBlank(message = "密码不能为空") String password) {}

    public record UpdateProfileReq(@Size(min = 2, max = 20, message = "昵称长度需为 2-20 个字符") String nickname,
                                   @Size(max = 255, message = "头像地址过长") String avatarUrl,
                                   @Email(message = "邮箱格式不正确") @Size(max = 100) String email,
                                   @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确") String phone) {}

    public record ChangePasswordReq(@NotBlank(message = "旧密码不能为空") String oldPassword,
                                    @NotBlank(message = "新密码不能为空") @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,32}$", message = "新密码需为 8-32 位且同时包含字母和数字") String newPassword) {}

    public record PreferenceReq(List<Long> categoryIds, @DecimalMin(value = "0", message = "最低预算不能小于 0") @Digits(integer = 8, fraction = 2) BigDecimal minPrice,
                                @DecimalMin(value = "0", message = "最高预算不能小于 0") @Digits(integer = 8, fraction = 2) BigDecimal maxPrice, List<String> tags) {}

    public record AddressReq(@NotBlank(message = "收货人不能为空") @Size(min = 2, max = 20, message = "收货人长度需为 2-20 字") String receiverName,
                             @NotBlank(message = "手机号不能为空") @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确") String phone,
                             @NotBlank(message = "省份不能为空") @Size(max = 40) String province,
                             @NotBlank(message = "城市不能为空") @Size(max = 40) String city,
                             @NotBlank(message = "区县不能为空") @Size(max = 40) String district,
                             @NotBlank(message = "详细地址不能为空") @Size(min = 5, max = 200, message = "详细地址长度需为 5-200 字") String detailAddress,
                             Boolean isDefault) {}

    public record CategoryReq(@NotNull(message = "父分类不能为空") Long parentId,
                              @NotBlank(message = "分类名称不能为空") @Size(min = 1, max = 20, message = "分类名称长度需为 1-20 字") String name,
                              @Size(max = 255) String iconUrl, Integer sortNo) {}

    public record CategoryUpdateReq(@Size(min = 1, max = 20, message = "分类名称长度需为 1-20 字") String name,
                                    @Size(max = 255) String iconUrl, Integer sortNo) {}

    public record StatusReq(@NotBlank(message = "状态不能为空") String status) {}

    public record ProductSaveReq(@NotNull(message = "分类不能为空") Long categoryId,
                                 @NotBlank(message = "商品名称不能为空") @Size(min = 2, max = 100, message = "商品名称长度需为 2-100 字") String name,
                                 @Size(max = 150, message = "副标题不能超过 150 字") String subtitle,
                                 @Size(max = 60, message = "品牌不能超过 60 字") String brand,
                                 @NotNull(message = "售价不能为空") @DecimalMin(value = "0.01", message = "售价必须大于 0") @Digits(integer = 8, fraction = 2) BigDecimal price,
                                 @DecimalMin(value = "0.01", message = "原价必须大于 0") @Digits(integer = 8, fraction = 2) BigDecimal originalPrice,
                                 @NotNull(message = "库存不能为空") @Min(value = 0, message = "库存不能小于 0") @Max(value = 999999, message = "库存过大") Integer stock,
                                 @Size(max = 10) String unit, String mainImage, List<String> images, @Size(max = 10000) String description,
                                 List<String> tags, List<AttributeReq> attributes, Integer version) {}

    public record AttributeReq(@Size(max = 30) String name, @Size(max = 100) String value) {}

    public record ProductVersionReq(Integer version) {}

    public record ReviewCreateReq(@NotNull(message = "订单项不能为空") Long orderItemId,
                                  @NotNull(message = "评分不能为空") @Min(value = 1, message = "评分需为 1-5") @Max(value = 5, message = "评分需为 1-5") Integer rating,
                                  @NotBlank(message = "评价内容不能为空") @Size(min = 5, max = 500, message = "评价内容需为 5-500 字") String content,
                                  @Size(max = 3, message = "最多上传 3 张图片") List<String> images, Boolean anonymous) {}

    public record CartAddReq(@NotNull(message = "商品不能为空") Long productId, @Min(value = 1, message = "数量需为 1-99") @Max(value = 99, message = "数量需为 1-99") Integer quantity) {}

    public record CartUpdateReq(@NotNull(message = "数量不能为空") @Min(value = 1, message = "数量需为 1-99") @Max(value = 99, message = "数量需为 1-99") Integer quantity) {}

    public record OrderItemReq(@NotNull(message = "商品不能为空") Long productId,
                               @NotNull(message = "数量不能为空") @Min(value = 1, message = "数量需为 1-99") @Max(value = 99, message = "数量需为 1-99") Integer quantity) {}

    public record CreateOrderReq(@NotNull(message = "收货地址不能为空") Long addressId,
                                 @NotBlank(message = "下单来源不能为空") String source,
                                 List<Long> cartItemIds, @Valid List<OrderItemReq> items,
                                 @Size(max = 200, message = "备注不能超过 200 字") String remark) {}

    public record CancelReq(@Size(max = 200, message = "取消原因不能超过 200 字") String reason) {}

    public record ShipReq(@NotBlank(message = "物流公司不能为空") @Size(min = 1, max = 50) String shippingCompany,
                          @NotBlank(message = "运单号不能为空") @Size(min = 1, max = 64) String trackingNo) {}

    public record BehaviorEventReq(String eventId, String type, Long productId, String keyword, String scene,
                                   String requestId, Integer position, Integer dwellMs) {}

    public record BehaviorBatchReq(@NotNull(message = "事件列表不能为空") @Size(max = 50, message = "单次最多上报 50 条行为") List<BehaviorEventReq> events) {}

    public record ExposureReq(@NotBlank(message = "requestId 不能为空") String requestId,
                              @NotEmpty(message = "productIds 不能为空") @Size(max = 50, message = "最多上报 50 个商品") List<Long> productIds) {}

    public record RecFeedbackReq(@NotNull(message = "商品不能为空") Long productId, String scene, String requestId, String type) {}

    public record AiSessionReq(@Size(min = 1, max = 60, message = "会话标题长度需为 1-60 字") String title) {}

    public record AiStreamReq(@NotBlank(message = "消息内容不能为空") @Size(min = 1, max = 2000, message = "消息长度需为 1-2000 字") String content,
                              @NotBlank(message = "clientMessageId 不能为空") @Size(min = 16, max = 64, message = "clientMessageId 长度需为 16-64 位") String clientMessageId) {}

    public record AiFeedbackReq(@NotBlank(message = "反馈类型不能为空") String type,
                                @Size(max = 300, message = "反馈原因不能超过 300 字") String reason) {}

    public record KbCreateReq(@NotBlank(message = "文档标题不能为空") @Size(min = 1, max = 150, message = "文档标题长度需为 1-150 字") String title,
                              @NotBlank(message = "文档类型不能为空") String docType,
                              @NotBlank(message = "文档内容不能为空") @Size(min = 1, max = 50000, message = "文档内容长度需为 1-50000 字") String content) {}

    public record KbUpdateReq(@Size(min = 1, max = 150, message = "文档标题长度需为 1-150 字") String title,
                              @NotBlank(message = "文档内容不能为空") @Size(min = 1, max = 50000, message = "文档内容长度需为 1-50000 字") String content) {}

    public record KbRollbackReq(@NotNull(message = "目标版本不能为空") Long versionId) {}

    public record TicketCreateReq(@NotBlank(message = "工单类型不能为空") String category,
                                  @NotBlank(message = "工单主题不能为空") @Size(min = 2, max = 100, message = "主题长度需为 2-100 字") String subject,
                                  @NotBlank(message = "问题描述不能为空") @Size(min = 5, max = 2000, message = "描述长度需为 5-2000 字") String description,
                                  Long sessionId) {}

    public record TicketMessageReq(@NotBlank(message = "留言内容不能为空") @Size(min = 1, max = 2000, message = "留言长度需为 1-2000 字") String content) {}

    public record TriggerJobReq(@NotBlank(message = "任务类型不能为空") String jobType) {}
}
