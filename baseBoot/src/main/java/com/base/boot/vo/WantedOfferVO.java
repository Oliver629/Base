package com.base.boot.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 求购响应报价视图对象。 */
@Data
public class WantedOfferVO {

    private Long id;
    private Long wantedId;

    private Long sellerId;
    private String sellerNickname;
    private String sellerAvatar;
    private Boolean sellerCampusVerified;

    private Long itemId;
    private String itemTitle;
    private String itemCover;
    private BigDecimal itemPrice;
    private Integer itemStatus;

    private BigDecimal offerPrice;
    private String message;
    private LocalDateTime createTime;
}
