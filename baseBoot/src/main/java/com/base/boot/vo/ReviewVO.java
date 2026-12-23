package com.base.boot.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 单条交易评价视图对象。 */
@Data
public class ReviewVO {

    private Long id;
    private String orderNo;
    private Long itemId;
    private String itemTitle;
    private String itemCover;

    private Long reviewerId;
    private String reviewerNickname;
    private String reviewerAvatar;

    private Long targetUserId;
    private String targetUserNickname;
    private String targetUserAvatar;

    /** 评价方角色：1=买家评卖家 2=卖家评买家 */
    private Integer reviewerRole;
    private Integer rating;
    private String content;
    private LocalDateTime createTime;
}
