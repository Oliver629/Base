package com.base.boot.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 商品列表查询条件。 */
@Data
public class ItemQuery {

    /** 关键词：模糊匹配标题或描述 */
    private String keyword;

    private Long categoryId;

    /** 1=二手售卖 2=闲置租赁 */
    private Integer tradeType;

    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    /** 状态（公开列表固定只查上架商品；我的发布列表可按状态筛选） */
    private Integer status;

    /** 排序方式：latest(默认最新)、price_asc、price_desc、views */
    private String sortBy;
}
