package com.base.boot.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 求购需求视图对象。 */
@Data
public class WantedVO {

    private Long id;
    private Long buyerId;
    private String buyerNickname;
    private String buyerAvatar;
    private Boolean buyerCampusVerified;

    private Long categoryId;
    private String categoryName;

    private String title;
    private String description;
    private String referenceImage;
    private BigDecimal expectedPrice;
    private String location;

    /** 0=已关闭 1=求购中 2=已求到 */
    private Integer status;

    private Integer viewCount;
    private Long offerCount;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
