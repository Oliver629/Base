package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.dto.ReviewCreateRequest;
import com.base.boot.entity.Order;
import com.base.boot.entity.Review;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.OrderMapper;
import com.base.boot.mapper.ReviewMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.service.NotificationService;
import com.base.boot.service.ReviewService;
import com.base.boot.vo.OrderReviewPairVO;
import com.base.boot.vo.ReviewVO;
import com.base.boot.vo.SellerReviewSummaryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO createReview(String username, ReviewCreateRequest request) {
        User currentUser = requireUser(username);
        Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getOrderNo, request.getOrderNo().trim()));
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }

        int reviewerRole;
        Long targetUserId;
        if (Objects.equals(order.getBuyerId(), currentUser.getId())) {
            reviewerRole = 1;
            targetUserId = order.getSellerId();
        } else if (Objects.equals(order.getSellerId(), currentUser.getId())) {
            reviewerRole = 2;
            targetUserId = order.getBuyerId();
        } else {
            throw new BusinessException(403, "仅订单买卖双方本人可发表评价");
        }

        if (!Objects.equals(order.getStatus(), 4)) {
            throw new BusinessException(400, "确认收货完成交易后才能评价");
        }
        if (count(Wrappers.<Review>lambdaQuery()
                .eq(Review::getOrderId, order.getId())
                .eq(Review::getReviewerRole, reviewerRole)) > 0) {
            throw new BusinessException(400, "你已评价过该订单，请勿重复提交");
        }

        Review review = new Review();
        review.setOrderId(order.getId());
        review.setOrderNo(order.getOrderNo());
        review.setItemId(order.getItemId());
        review.setReviewerId(currentUser.getId());
        review.setTargetUserId(targetUserId);
        review.setReviewerRole(reviewerRole);
        review.setRating(request.getRating());
        review.setContent(request.getContent().trim());
        save(review);

        String reviewerName = StringUtils.hasText(currentUser.getNickname()) ? currentUser.getNickname() : currentUser.getUsername();
        String rolePrefix = reviewerRole == 1 ? "买家 " : "卖家 ";
        notificationService.send(targetUserId, "ORDER", "收到一条新的交易评价",
                rolePrefix + reviewerName + " 对订单 " + order.getOrderNo() + " 给出了 " + review.getRating() + " 星评价",
                order.getOrderNo());

        return toVOList(List.of(review)).get(0);
    }

    @Override
    public OrderReviewPairVO getByOrderNo(String username, String orderNo) {
        User currentUser = requireUser(username);
        Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery().eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!Objects.equals(order.getBuyerId(), currentUser.getId())
                && !Objects.equals(order.getSellerId(), currentUser.getId())
                && !isAdmin(currentUser.getId())) {
            throw new BusinessException(403, "无权查看该订单评价");
        }
        List<Review> reviews = list(Wrappers.<Review>lambdaQuery().eq(Review::getOrderId, order.getId()));
        List<ReviewVO> voList = toVOList(reviews);

        OrderReviewPairVO pair = new OrderReviewPairVO();
        pair.setOrderNo(order.getOrderNo());
        for (ReviewVO vo : voList) {
            if (Objects.equals(vo.getReviewerRole(), 2)) {
                pair.setSellerReview(vo);
            } else {
                pair.setBuyerReview(vo);
            }
        }
        return pair;
    }

    @Override
    public SellerReviewSummaryVO getSellerSummary(Long sellerId, Page<Review> page) {
        return buildSummaryByTarget(sellerId, 1, page);
    }

    @Override
    public SellerReviewSummaryVO getBuyerReceivedSummary(Long buyerId, Page<Review> page) {
        return buildSummaryByTarget(buyerId, 2, page);
    }

    @Override
    public IPage<ReviewVO> pageBuyerReviews(Long buyerId, Page<Review> page) {
        User buyer = userMapper.selectById(buyerId);
        if (buyer == null) {
            throw new BusinessException(404, "用户不存在");
        }
        IPage<Review> reviewPage = baseMapper.selectPage(page, Wrappers.<Review>lambdaQuery()
                .eq(Review::getReviewerId, buyerId)
                .eq(Review::getReviewerRole, 1)
                .orderByDesc(Review::getId));
        Page<ReviewVO> voPage = new Page<>(reviewPage.getCurrent(), reviewPage.getSize(), reviewPage.getTotal());
        voPage.setRecords(toVOList(reviewPage.getRecords()));
        return voPage;
    }

    private SellerReviewSummaryVO buildSummaryByTarget(Long targetUserId, int reviewerRole, Page<Review> page) {
        User targetUser = userMapper.selectById(targetUserId);
        if (targetUser == null) {
            throw new BusinessException(404, "用户不存在");
        }

        List<Review> allRatings = list(Wrappers.<Review>lambdaQuery()
                .select(Review::getRating)
                .eq(Review::getTargetUserId, targetUserId)
                .eq(Review::getReviewerRole, reviewerRole));

        long total = allRatings.size();
        long goodCount = allRatings.stream()
                .filter(r -> r.getRating() != null && r.getRating() >= 4)
                .count();
        double avgRating = total == 0 ? 5.0 : Math.round(
                allRatings.stream().mapToInt(Review::getRating).average().orElse(5.0) * 10.0) / 10.0;
        double goodRate = total == 0 ? 100.0 : Math.round((goodCount * 1000.0) / total) / 10.0;

        IPage<Review> reviewPage = baseMapper.selectPage(page, Wrappers.<Review>lambdaQuery()
                .eq(Review::getTargetUserId, targetUserId)
                .eq(Review::getReviewerRole, reviewerRole)
                .orderByDesc(Review::getId));
        Page<ReviewVO> voPage = new Page<>(reviewPage.getCurrent(), reviewPage.getSize(), reviewPage.getTotal());
        voPage.setRecords(toVOList(reviewPage.getRecords()));

        SellerReviewSummaryVO summary = new SellerReviewSummaryVO();
        summary.setSellerId(targetUser.getId());
        summary.setSellerNickname(StringUtils.hasText(targetUser.getNickname()) ? targetUser.getNickname() : targetUser.getUsername());
        summary.setSellerAvatar(targetUser.getAvatar());
        summary.setTotalCount(total);
        summary.setGoodCount(goodCount);
        summary.setGoodRate(goodRate);
        summary.setAvgRating(avgRating);
        summary.setReviews(voPage);
        return summary;
    }

    private List<ReviewVO> toVOList(List<Review> records) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> userIds = new java.util.HashSet<>();
        records.forEach(r -> {
            if (r.getReviewerId() != null) {
                userIds.add(r.getReviewerId());
            }
            if (r.getTargetUserId() != null) {
                userIds.add(r.getTargetUserId());
            }
        });
        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap() :
                userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        Set<Long> orderIds = records.stream().map(Review::getOrderId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Order> orderMap = orderIds.isEmpty() ? Collections.emptyMap() :
                orderMapper.selectBatchIds(orderIds).stream()
                        .collect(Collectors.toMap(Order::getId, Function.identity(), (a, b) -> a));

        return records.stream().map(r -> {
            ReviewVO vo = new ReviewVO();
            BeanUtils.copyProperties(r, vo);
            User reviewer = userMap.get(r.getReviewerId());
            if (reviewer != null) {
                vo.setReviewerNickname(StringUtils.hasText(reviewer.getNickname()) ? reviewer.getNickname() : reviewer.getUsername());
                vo.setReviewerAvatar(reviewer.getAvatar());
            }
            User targetUser = userMap.get(r.getTargetUserId());
            if (targetUser != null) {
                vo.setTargetUserNickname(StringUtils.hasText(targetUser.getNickname()) ? targetUser.getNickname() : targetUser.getUsername());
                vo.setTargetUserAvatar(targetUser.getAvatar());
            }
            Order order = orderMap.get(r.getOrderId());
            if (order != null) {
                vo.setItemTitle(order.getItemTitle());
                vo.setItemCover(order.getItemCover());
            }
            return vo;
        }).toList();
    }

    private User requireUser(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return user;
    }

    private boolean isAdmin(Long userId) {
        return userMapper.selectRolesByUserId(userId).stream()
                .anyMatch(role -> "ADMIN".equals(role.getRoleCode()));
    }
}
