package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 二手交易订单实体，对应 biz_order 表。 */
@Data
@TableName("biz_order")
public class Order {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;
    private Long itemId;
    private String itemTitle;
    private String itemCover;
    private Long buyerId;
    private Long sellerId;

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
    private String payOutTradeNo;
    private String payTradeNo;
    private LocalDateTime payTime;
    private BigDecimal refundAmount;
    private LocalDateTime refundTime;

    private LocalDateTime expireTime;
    private LocalDateTime deliverTime;
    private LocalDateTime finishTime;
    private LocalDateTime cancelTime;
    private String cancelReason;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
