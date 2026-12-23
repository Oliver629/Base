package com.base.boot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.ReviewCreateRequest;
import com.base.boot.entity.Review;
import com.base.boot.vo.OrderReviewPairVO;
import com.base.boot.vo.ReviewVO;
import com.base.boot.vo.SellerReviewSummaryVO;

public interface ReviewService extends IService<Review> {

    ReviewVO createReview(String username, ReviewCreateRequest request);

    OrderReviewPairVO getByOrderNo(String username, String orderNo);

    SellerReviewSummaryVO getSellerSummary(Long sellerId, Page<Review> page);

    SellerReviewSummaryVO getBuyerReceivedSummary(Long buyerId, Page<Review> page);

    IPage<ReviewVO> pageBuyerReviews(Long buyerId, Page<Review> page);
}
