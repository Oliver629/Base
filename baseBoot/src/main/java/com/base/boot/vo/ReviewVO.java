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

    private Long sellerId;
    private Integer rating;
    private String content;
    private LocalDateTime createTime;
}
