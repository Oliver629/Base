package com.base.boot.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 用户公开主页概览（脱敏，不含密码/手机号/邮箱等隐私信息）。 */
@Data
public class UserPublicVO {

    private Long id;
    private String nickname;
    private String avatar;

    /** 是否已通过安大教育邮箱认证（@ahu.edu.cn） */
    private Boolean campusVerified;

    private LocalDateTime createTime;

    private Long onSaleItemCount;
    private Long soldItemCount;
    private Long wantedCount;
    private Long sellerReviewCount;
    private Double sellerGoodRate;
    private Double sellerAvgRating;
    private Long buyerReceivedReviewCount;
    private Double buyerGoodRate;
    private Double buyerAvgRating;
    private Long buyerReviewCount;
}
