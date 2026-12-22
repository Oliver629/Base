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
        User buyer = requireUser(username);
        Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getOrderNo, request.getOrderNo().trim()));
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!Objects.equals(order.getBuyerId(), buyer.getId())) {
            throw new BusinessException(403, "仅订单买家本人可发表评价");
        }
        if (!Objects.equals(order.getStatus(), 4)) {
            throw new BusinessException(400, "确认收货完成交易后才能评价");
        }
        if (count(Wrappers.<Review>lambdaQuery().eq(Review::getOrderId, order.getId())) > 0) {
            throw new BusinessException(400, "该订单已完成评价，请勿重复提交");
        }

        Review review = new Review();
        review.setOrderId(order.getId());
        review.setOrderNo(order.getOrderNo());
        review.setItemId(order.getItemId());
        review.setReviewerId(buyer.getId());
        review.setSellerId(order.getSellerId());
        review.setRating(request.getRating());
        review.setContent(request.getContent().trim());
        save(review);

        String buyerName = StringUtils.hasText(buyer.getNickname()) ? buyer.getNickname() : buyer.getUsername();
        notificationService.send(order.getSellerId(), "ORDER", "收到一条新的交易评价",
                buyerName + " 对订单 " + order.getOrderNo() + " 给出了 " + review.getRating() + " 星评价",
                order.getOrderNo());

        return toVOList(List.of(review)).get(0);
    }

    @Override
    public ReviewVO getByOrderNo(String username, String orderNo) {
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
        Review review = getOne(Wrappers.<Review>lambdaQuery().eq(Review::getOrderId, order.getId()));
        return review == null ? null : toVOList(List.of(review)).get(0);
    }

    @Override
    public SellerReviewSummaryVO getSellerSummary(Long sellerId, Page<Review> page) {
        User seller = userMapper.selectById(sellerId);
        if (seller == null) {
            throw new BusinessException(404, "卖家不存在");
        }

        List<Review> allRatings = list(Wrappers.<Review>lambdaQuery()
                .select(Review::getRating)
                .eq(Review::getSellerId, sellerId));

        long total = allRatings.size();
        long goodCount = allRatings.stream()
                .filter(r -> r.getRating() != null && r.getRating() >= 4)
                .count();
        double avgRating = total == 0 ? 5.0 : Math.round(
                allRatings.stream().mapToInt(Review::getRating).average().orElse(5.0) * 10.0) / 10.0;
        double goodRate = total == 0 ? 100.0 : Math.round((goodCount * 1000.0) / total) / 10.0;

        IPage<Review> reviewPage = baseMapper.selectPage(page, Wrappers.<Review>lambdaQuery()
                .eq(Review::getSellerId, sellerId)
                .orderByDesc(Review::getId));
        Page<ReviewVO> voPage = new Page<>(reviewPage.getCurrent(), reviewPage.getSize(), reviewPage.getTotal());
        voPage.setRecords(toVOList(reviewPage.getRecords()));

        SellerReviewSummaryVO summary = new SellerReviewSummaryVO();
        summary.setSellerId(seller.getId());
        summary.setSellerNickname(StringUtils.hasText(seller.getNickname()) ? seller.getNickname() : seller.getUsername());
        summary.setSellerAvatar(seller.getAvatar());
        summary.setTotalCount(total);
        summary.setGoodCount(goodCount);
        summary.setGoodRate(goodRate);
        summary.setAvgRating(avgRating);
        summary.setReviews(voPage);
        return summary;
    }

    @Override
    public IPage<ReviewVO> pageBuyerReviews(Long buyerId, Page<Review> page) {
        User buyer = userMapper.selectById(buyerId);
        if (buyer == null) {
            throw new BusinessException(404, "用户不存在");
        }
        IPage<Review> reviewPage = baseMapper.selectPage(page, Wrappers.<Review>lambdaQuery()
                .eq(Review::getReviewerId, buyerId)
                .orderByDesc(Review::getId));
        Page<ReviewVO> voPage = new Page<>(reviewPage.getCurrent(), reviewPage.getSize(), reviewPage.getTotal());
        voPage.setRecords(toVOList(reviewPage.getRecords()));
        return voPage;
    }

    private List<ReviewVO> toVOList(List<Review> records) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> reviewerIds = records.stream().map(Review::getReviewerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = reviewerIds.isEmpty() ? Collections.emptyMap() :
                userMapper.selectBatchIds(reviewerIds).stream()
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
