package com.shiguang.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 全部数据库实体（静态内部类，字段与 6.x 表结构一一对应）。
 */
public final class Entities {
    private Entities() {}

    @Data
    @TableName("sys_user")
    public static class User {
        @TableId(type = IdType.AUTO)
        private Long id;
        private String username;
        private String passwordHash;
        private String nickname;
        private String avatarUrl;
        private String phone;
        private String email;
        private String role;
        private String status;
        private Integer tokenVersion;
        private LocalDateTime lastLoginAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("user_preference")
    public static class UserPreference {
        @TableId(type = IdType.INPUT)
        private Long userId;
        private String categoryIds;
        private BigDecimal minPrice;
        private BigDecimal maxPrice;
        private String tags;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("user_address")
    public static class UserAddress {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long userId;
        private String receiverName;
        private String phone;
        private String province;
        private String city;
        private String district;
        private String detailAddress;
        private Integer isDefault;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("product_category")
    public static class ProductCategory {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long parentId;
        private Integer level;
        private String name;
        private String iconUrl;
        private Integer sortNo;
        private String status;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime deletedAt;
    }

    @Data
    @TableName("product")
    public static class Product {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long categoryId;
        private String name;
        private String subtitle;
        private String brand;
        private BigDecimal price;
        private BigDecimal originalPrice;
        private Integer stock;
        private String unit;
        private String mainImage;
        private String images;
        private String description;
        private String tags;
        private String attributes;
        private String searchText;
        private String status;
        private Integer salesCount;
        private Integer favoriteCount;
        private Integer reviewCount;
        private BigDecimal ratingAvg;
        private Integer version;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime deletedAt;
    }

    @Data
    @TableName("cart_item")
    public static class CartItem {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long userId;
        private Long productId;
        private Integer quantity;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("favorite")
    public static class Favorite {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long userId;
        private Long productId;
        private LocalDateTime createdAt;
    }

    @Data
    @TableName("trade_order")
    public static class TradeOrder {
        @TableId(type = IdType.AUTO)
        private Long id;
        private String orderNo;
        private Long userId;
        private String idempotencyKey;
        private String status;
        private BigDecimal totalAmount;
        private String receiverName;
        private String receiverPhone;
        private String receiverAddress;
        private String remark;
        private String shippingCompany;
        private String trackingNo;
        private LocalDateTime expiresAt;
        private LocalDateTime paidAt;
        private LocalDateTime shippedAt;
        private LocalDateTime completedAt;
        private LocalDateTime cancelledAt;
        private String cancelReason;
        private Integer version;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("order_item")
    public static class OrderItem {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long orderId;
        private Long productId;
        private String productName;
        private String productImage;
        private Long categoryId;
        private BigDecimal price;
        private Integer quantity;
        private BigDecimal subtotal;
        private LocalDateTime createdAt;
    }

    @Data
    @TableName("order_status_log")
    public static class OrderStatusLog {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long orderId;
        private String fromStatus;
        private String toStatus;
        private String operatorType;
        private Long operatorId;
        private String remark;
        private LocalDateTime createdAt;
    }

    @Data
    @TableName("review")
    public static class Review {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long orderItemId;
        private Long orderId;
        private Long userId;
        private Long productId;
        private Integer rating;
        private String content;
        private String images;
        private Integer anonymous;
        private String status;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("user_behavior")
    public static class UserBehavior {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long userId;
        private String eventId;
        private String behaviorType;
        private Long productId;
        private String keyword;
        private String scene;
        private String requestId;
        private Integer position;
        private Integer dwellMs;
        private LocalDateTime occurredAt;
    }

    @Data
    @TableName("rec_config")
    public static class RecConfig {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Integer versionNo;
        private String status;
        private String weights;
        private String behaviorWeights;
        private String params;
        private Long createdBy;
        private LocalDateTime createdAt;
        private LocalDateTime activatedAt;
    }

    @Data
    @TableName("rec_item_similarity")
    public static class RecItemSimilarity {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long itemId;
        private Long similarItemId;
        private BigDecimal itemcfScore;
        private BigDecimal contentScore;
        private BigDecimal finalScore;
        private Integer rankNo;
        private LocalDateTime computedAt;
    }

    @Data
    @TableName("rec_item_stat")
    public static class RecItemStat {
        @TableId(type = IdType.INPUT)
        private Long productId;
        @TableField("view_7d")
        private Integer view7d;
        @TableField("favorite_7d")
        private Integer favorite7d;
        @TableField("cart_7d")
        private Integer cart7d;
        @TableField("purchase_7d")
        private Integer purchase7d;
        private BigDecimal hotScore;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("rec_user_profile")
    public static class RecUserProfile {
        @TableId(type = IdType.INPUT)
        private Long userId;
        private String categoryWeights;
        private String tagWeights;
        private String priceBand;
        private Integer viewCount;
        private Integer favoriteCount;
        private Integer cartCount;
        private Integer purchaseCount;
        private Integer effectiveBehaviorCount;
        private String profileStage;
        private LocalDateTime lastActiveAt;
        private LocalDateTime rebuiltAt;
    }

    @Data
    @TableName("rec_exposure")
    public static class RecExposure {
        @TableId(type = IdType.AUTO)
        private Long id;
        private String requestId;
        private Long userId;
        private String scene;
        private Long productId;
        private Long categoryId;
        private Integer configVersion;
        private String recallSources;
        private BigDecimal score;
        private Integer rankNo;
        private String reasonCode;
        private LocalDateTime viewedAt;
        private LocalDateTime clickedAt;
        private LocalDateTime orderedAt;
        private LocalDateTime createdAt;
    }

    @Data
    @TableName("rec_eval_report")
    public static class RecEvalReport {
        @TableId(type = IdType.AUTO)
        private Long id;
        private String batchId;
        private String algorithm;
        private Integer k;
        private String params;
        private LocalDateTime datasetStart;
        private LocalDateTime datasetEnd;
        private Integer sampleUsers;
        private BigDecimal precisionAtK;
        private BigDecimal recallAtK;
        private BigDecimal ndcgAtK;
        private BigDecimal coverage;
        private BigDecimal diversity;
        private Long createdBy;
        private LocalDateTime createdAt;
    }

    @Data
    @TableName("ai_session")
    public static class AiSession {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long userId;
        private String title;
        private String contextSummary;
        private Long summaryUntilMessageId;
        private Integer messageCount;
        private LocalDateTime lastMessageAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime deletedAt;
    }

    @Data
    @TableName("ai_message")
    public static class AiMessage {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long sessionId;
        private Long userId;
        private String role;
        private String content;
        private String status;
        private String answerMode;
        private String clientMessageId;
        private String citations;
        private String products;
        private String toolTraces;
        private String model;
        private Integer promptTokens;
        private Integer completionTokens;
        private Integer firstTokenMs;
        private Integer latencyMs;
        private String finishReason;
        private String errorCode;
        private String feedback;
        private String feedbackReason;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("kb_document")
    public static class KbDocument {
        @TableId(type = IdType.AUTO)
        private Long id;
        private String title;
        private String docType;
        private String sourceType;
        private Long sourceId;
        private String status;
        private Long activeVersionId;
        private Long createdBy;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime deletedAt;
    }

    @Data
    @TableName("kb_document_version")
    public static class KbDocumentVersion {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long documentId;
        private Integer versionNo;
        private String status;
        private String content;
        private String contentHash;
        private Integer chunkCount;
        private String embeddingModel;
        private String errorMessage;
        private Long createdBy;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime activatedAt;
    }

    @Data
    @TableName("kb_chunk")
    public static class KbChunk {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long documentId;
        private Long versionId;
        private Integer chunkIndex;
        private String content;
        private String metadata;
        private byte[] embedding;
        private Integer embeddingDim;
        private String embeddingModel;
        private LocalDateTime createdAt;
    }

    @Data
    @TableName("service_ticket")
    public static class ServiceTicket {
        @TableId(type = IdType.AUTO)
        private Long id;
        private String ticketNo;
        private Long userId;
        private String source;
        private String category;
        private String subject;
        private String description;
        private String contextSnapshot;
        private String status;
        private Long aiSessionId;
        private LocalDateTime userLastReadAt;
        private LocalDateTime adminLastReadAt;
        private LocalDateTime lastMessageAt;
        private LocalDateTime closedAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @TableName("service_ticket_message")
    public static class ServiceTicketMessage {
        @TableId(type = IdType.AUTO)
        private Long id;
        private Long ticketId;
        private String senderType;
        private Long senderId;
        private String content;
        private LocalDateTime createdAt;
    }

    @Data
    @TableName("job_execution")
    public static class JobExecution {
        @TableId(type = IdType.AUTO)
        private Long id;
        private String jobType;
        private String status;
        private Long triggeredBy;
        private String params;
        private String result;
        private String errorMessage;
        private LocalDateTime startedAt;
        private LocalDateTime finishedAt;
    }
}
