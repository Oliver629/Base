package com.base.boot.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 商品视图对象：聚合分类名与脱敏后的卖家信息，避免暴露敏感字段。 */
@Data
public class ItemVO {

    private Long id;
    private Long sellerId;
    private String sellerNickname;
    private String sellerAvatar;

    private Long categoryId;
    private String categoryName;

    private String title;
    private String description;
    private String coverImage;
    private List<String> images;

    /** 1=二手售卖 2=闲置租赁 */
    private Integer tradeType;

    private BigDecimal price;
    private BigDecimal deposit;
    private BigDecimal originalPrice;
    private String conditionLevel;
    private String location;
    private Integer stock;
    private Integer viewCount;

    /** 0=下架 1=上架(在售/可租) 2=交易中/已租出 3=已售出 */
    private Integer status;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
