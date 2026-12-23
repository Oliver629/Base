package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 交易评价实体，对应 biz_review 表。 */
@Data
@TableName("biz_review")
public class Review {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private String orderNo;
    private Long itemId;
    private Long reviewerId;
    private Long targetUserId;

    /** 评价方角色：1=买家评卖家 2=卖家评买家 */
    private Integer reviewerRole;

    /** 评分：1~5 星 */
    private Integer rating;

    private String content;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createTime;
}
