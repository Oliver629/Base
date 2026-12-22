package com.base.boot.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

/** 卖家信用与评价汇总视图对象。 */
@Data
public class SellerReviewSummaryVO {

    private Long sellerId;
    private String sellerNickname;
    private String sellerAvatar;

    /** 评价总条数 */
    private Long totalCount;

    /** 好评数（4~5 星） */
    private Long goodCount;

    /** 好评率百分比（0~100，保留 1 位小数） */
    private Double goodRate;

    /** 平均星级（0~5，保留 1 位小数） */
    private Double avgRating;

    /** 分页评价列表 */
    private IPage<ReviewVO> reviews;
}
