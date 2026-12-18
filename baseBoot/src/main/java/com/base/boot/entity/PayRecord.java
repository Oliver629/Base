package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 支付宝资金流水实体，对应 biz_pay_record 表。 */
@Data
@TableName("biz_pay_record")
public class PayRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private String orderNo;

    /** PAY / REFUND */
    private String bizType;

    /** PAGE / WAP */
    private String channel;

    private String outBizNo;
    private String alipayNo;
    private BigDecimal amount;

    /** 0=处理中 1=成功 2=失败/关闭 */
    private Integer status;

    private String payContent;
    private String notifyData;
    private String errorMsg;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
