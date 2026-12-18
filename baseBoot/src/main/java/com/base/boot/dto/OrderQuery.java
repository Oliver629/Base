package com.base.boot.dto;

import lombok.Data;

/** 订单列表查询条件。 */
@Data
public class OrderQuery {

    private String orderNo;

    /** 模糊匹配商品标题 */
    private String keyword;

    /** 0=待支付 1=待交付 2=待收货 4=已完成 5=已取消 */
    private Integer status;
}
