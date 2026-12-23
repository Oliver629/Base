package com.base.boot.vo;

import lombok.Data;

/** 订单双向评价视图（买家评卖家 + 卖家评买家）。 */
@Data
public class OrderReviewPairVO {

    private String orderNo;

    /** 买家对卖家的评价（reviewerRole=1），未评价时为 null */
    private ReviewVO buyerReview;

    /** 卖家对买家的评价（reviewerRole=2），未评价时为 null */
    private ReviewVO sellerReview;
}
