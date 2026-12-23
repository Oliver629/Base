package com.base.boot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.common.Result;
import com.base.boot.dto.ReviewCreateRequest;
import com.base.boot.service.ReviewService;
import com.base.boot.vo.OrderReviewPairVO;
import com.base.boot.vo.ReviewVO;
import com.base.boot.vo.SellerReviewSummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
@Tag(name = "交易评价与双向信用", description = "买卖双方确认收货后双向互评、卖家/买家好评率与历史评价")
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    @Operation(summary = "提交订单评价（已完成订单的买家或卖家本人）")
    public Result<ReviewVO> create(@AuthenticationPrincipal UserDetails userDetails,
                                   @Valid @RequestBody ReviewCreateRequest request) {
        return Result.ok(reviewService.createReview(userDetails.getUsername(), request));
    }

    @GetMapping("/order/{orderNo}")
    @Operation(summary = "查询指定订单的双向评价（包含 buyerReview 与 sellerReview）")
    public Result<OrderReviewPairVO> getByOrder(@AuthenticationPrincipal UserDetails userDetails,
                                                @PathVariable String orderNo) {
        return Result.ok(reviewService.getByOrderNo(userDetails.getUsername(), orderNo));
    }

    @GetMapping("/seller/{sellerId}")
    @Operation(summary = "查询用户作为卖家收到的信用汇总与历史评价分页（游客可访问）")
    public Result<SellerReviewSummaryVO> sellerSummary(@PathVariable Long sellerId,
                                                       @RequestParam(defaultValue = "1") Integer page,
                                                       @RequestParam(defaultValue = "10") Integer size) {
        return Result.ok(reviewService.getSellerSummary(sellerId,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/buyer-received/{buyerId}")
    @Operation(summary = "查询用户作为买家收到的卖家评价汇总与分页（游客可访问）")
    public Result<SellerReviewSummaryVO> buyerReceivedSummary(@PathVariable Long buyerId,
                                                              @RequestParam(defaultValue = "1") Integer page,
                                                              @RequestParam(defaultValue = "10") Integer size) {
        return Result.ok(reviewService.getBuyerReceivedSummary(buyerId,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/buyer/{buyerId}")
    @Operation(summary = "查询指定用户买别人东西时给出的评价分页（游客可访问）")
    public Result<IPage<ReviewVO>> buyerReviews(@PathVariable Long buyerId,
                                                @RequestParam(defaultValue = "1") Integer page,
                                                @RequestParam(defaultValue = "10") Integer size) {
        return Result.ok(reviewService.pageBuyerReviews(buyerId,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }
}
