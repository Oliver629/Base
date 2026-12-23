package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 求购需求实体，对应 biz_wanted 表。 */
@Data
@TableName("biz_wanted")
public class Wanted {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long buyerId;
    private Long categoryId;
    private String title;
    private String description;
    private String referenceImage;
    private BigDecimal expectedPrice;
    private String location;

    /** 0=已关闭 1=求购中 2=已求到 */
    private Integer status;

    private Integer viewCount;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
