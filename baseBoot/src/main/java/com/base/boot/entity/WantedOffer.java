package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 求购响应报价实体，对应 biz_wanted_offer 表。 */
@Data
@TableName("biz_wanted_offer")
public class WantedOffer {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long wantedId;
    private Long sellerId;

    /** 可选：关联卖家已上架的商品 id */
    private Long itemId;

    private BigDecimal offerPrice;
    private String message;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createTime;
}
