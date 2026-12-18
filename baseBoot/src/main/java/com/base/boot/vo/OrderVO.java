package com.base.boot.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 订单视图对象：含买卖双方脱敏信息及待支付辅助标识。 */
@Data
public class OrderVO {

    private Long id;
    private String orderNo;
    private Long itemId;
    private String itemTitle;
    private String itemCover;

    private Long buyerId;
    private String buyerNickname;
    private String buyerAvatar;

    private Long sellerId;
    private String sellerNickname;
    private String sellerAvatar;

    private BigDecimal unitPrice;
    private BigDecimal payAmount;
    private BigDecimal totalAmount;

    private String contactName;
    private String contactPhone;
    private String remark;

    /** 0=待支付 1=待交付 2=待收货 4=已完成 5=已取消 */
    private Integer status;

    /** 0=未支付 1=已支付 2=已退款 */
    private Integer payStatus;
    private String payTradeNo;
    private LocalDateTime payTime;
    private BigDecimal refundAmount;
    private LocalDateTime refundTime;

    /** 前端按钮辅助字段：是否仍需支付 */
    private Boolean needPay;

    private LocalDateTime expireTime;
    private LocalDateTime deliverTime;
    private LocalDateTime finishTime;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
