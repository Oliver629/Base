package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 二手闲置商品实体，对应 biz_item 表。 */
@Data
@TableName("biz_item")
public class Item {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sellerId;
    private Long categoryId;
    private String title;
    private String description;
    private String coverImage;
    private String images;

    private BigDecimal price;
    private BigDecimal originalPrice;
    private String conditionLevel;
    private String location;
    private Integer stock;
    private Integer viewCount;

    /** 0=下架 1=上架(在售) 2=交易中 3=已售出 */
    private Integer status;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
