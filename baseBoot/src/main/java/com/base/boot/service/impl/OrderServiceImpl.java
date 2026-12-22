package com.base.boot.service.impl;

import com.alipay.api.response.AlipayTradeQueryResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.config.AlipayProperties;
import com.base.boot.config.OrderProperties;
import com.base.boot.dto.OrderCreateRequest;
import com.base.boot.dto.OrderQuery;
import com.base.boot.entity.Item;
import com.base.boot.entity.Order;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.mapper.OrderMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.payment.AlipayGatewayClient;
import com.base.boot.payment.OrderRefundHelper;
import com.base.boot.service.NotificationService;
import com.base.boot.service.OrderService;
import com.base.boot.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ItemMapper itemMapper;
    private final UserMapper userMapper;
    private final OrderProperties orderProperties;
    private final AlipayProperties alipayProperties;
    private final AlipayGatewayClient alipayGatewayClient;
    private final OrderRefundHelper orderRefundHelper;
    private final NotificationService notificationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(String username, OrderCreateRequest request) {
        User buyer = requireUser(username);
        Item item = itemMapper.selectById(request.getItemId());
        if (item == null || !Objects.equals(item.getStatus(), 1)) {
            throw new BusinessException(400, "商品不存在或已下架/已售出");
        }
        if (Objects.equals(item.getSellerId(), buyer.getId())) {
            throw new BusinessException(400, "不能购买自己发布的商品");
        }

        // 数据库行级条件更新扣减库存，防止高并发两人同时拍下同一件闲置
        int locked = itemMapper.lockStock(item.getId());
        if (locked <= 0) {
            throw new BusinessException(400, "手慢了，该商品刚被他人拍下");
        }

        BigDecimal unitPrice = item.getPrice().setScale(2, RoundingMode.HALF_UP);
        LocalDateTime now = LocalDateTime.now();

        Order order = new Order();
        order.setOrderNo(generateOrderNo(now));
        order.setItemId(item.getId());
        order.setItemTitle(item.getTitle());
        order.setItemCover(item.getCoverImage());
        order.setBuyerId(buyer.getId());
        order.setSellerId(item.getSellerId());
        order.setUnitPrice(unitPrice);
        order.setPayAmount(unitPrice);
        order.setTotalAmount(unitPrice);
        order.setContactName(StringUtils.hasText(request.getContactName()) ? request.getContactName().trim() : buyer.getNickname());
        order.setContactPhone(StringUtils.hasText(request.getContactPhone()) ? request.getContactPhone().trim() : buyer.getPhone());
        order.setRemark(request.getRemark());
        order.setStatus(0);
        order.setPayStatus(0);
        order.setRefundAmount(BigDecimal.ZERO);
        order.setExpireTime(now.plusMinutes(orderProperties.getPayTimeoutMinutes()));

        save(order);
        return toVO(order);
    }

    @Override
    public OrderVO getDetail(String username, String orderNo) {
        User currentUser = requireUser(username);
        Order order = requireByOrderNo(orderNo);
        if (!Objects.equals(order.getBuyerId(), currentUser.getId())
                && !Objects.equals(order.getSellerId(), currentUser.getId())
                && !isAdmin(currentUser.getId())) {
            throw new BusinessException(403, "无权查看该订单");
        }
        return toVO(order);
    }

    @Override
    public IPage<OrderVO> pageBoughtOrders(String username, OrderQuery query, Page<Order> page) {
        User currentUser = requireUser(username);
        LambdaQueryWrapper<Order> wrapper = buildQueryWrapper(query)
                .eq(Order::getBuyerId, currentUser.getId());
        return toVOPage(baseMapper.selectPage(page, wrapper));
    }

    @Override
    public IPage<OrderVO> pageSoldOrders(String username, OrderQuery query, Page<Order> page) {
        User currentUser = requireUser(username);
        LambdaQueryWrapper<Order> wrapper = buildQueryWrapper(query)
                .eq(Order::getSellerId, currentUser.getId());
        return toVOPage(baseMapper.selectPage(page, wrapper));
    }

    @Override
    public IPage<OrderVO> pageAdminOrders(OrderQuery query, Page<Order> page) {
        return toVOPage(baseMapper.selectPage(page, buildQueryWrapper(query)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO cancelOrder(String username, String orderNo, String reason) {
        User currentUser = requireUser(username);
        Order order = requireByOrderNo(orderNo);
        boolean admin = isAdmin(currentUser.getId());
        boolean isBuyer = Objects.equals(order.getBuyerId(), currentUser.getId());
        boolean isSeller = Objects.equals(order.getSellerId(), currentUser.getId());

        if (!isBuyer && !isSeller && !admin) {
            throw new BusinessException(403, "无权操作该订单");
        }
        if (Objects.equals(order.getStatus(), 0) && !isBuyer && !admin) {
            throw new BusinessException(403, "待支付订单仅买家本人或管理员可取消");
        }
        if (!Objects.equals(order.getStatus(), 0) && !Objects.equals(order.getStatus(), 1)) {
            throw new BusinessException(400, "订单已交付或已结束，不能直接取消");
        }

        String finalReason = StringUtils.hasText(reason) ? reason.trim() : "用户主动取消订单";
        doCancelAndRefund(order, finalReason);
        Long targetUserId = isBuyer ? order.getSellerId() : order.getBuyerId();
        if (!Objects.equals(targetUserId, currentUser.getId())) {
            notificationService.send(targetUserId, "ORDER", "订单已取消",
                    "订单 " + order.getOrderNo() + "（" + order.getItemTitle() + "）已被对方取消：" + finalReason,
                    order.getOrderNo());
        }
        return toVO(requireByOrderNo(orderNo));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO deliverOrder(String username, String orderNo) {
        User currentUser = requireUser(username);
        Order order = requireByOrderNo(orderNo);
        if (!Objects.equals(order.getSellerId(), currentUser.getId()) && !isAdmin(currentUser.getId())) {
            throw new BusinessException(403, "仅卖家本人或管理员可执行交付/发货");
        }
        if (!Objects.equals(order.getStatus(), 1)) {
            throw new BusinessException(400, "当前订单不是待交付状态（需买家先完成支付）");
        }

        order.setStatus(2);
        order.setDeliverTime(LocalDateTime.now());
        updateById(order);
        notificationService.send(order.getBuyerId(), "ORDER", "卖家已确认交付",
                "你购买的「" + order.getItemTitle() + "」（订单 " + order.getOrderNo() + "）卖家已确认交付，收到货后请及时确认收货",
                order.getOrderNo());
        return toVO(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO confirmReceive(String username, String orderNo) {
        User currentUser = requireUser(username);
        Order order = requireByOrderNo(orderNo);
        if (!Objects.equals(order.getBuyerId(), currentUser.getId()) && !isAdmin(currentUser.getId())) {
            throw new BusinessException(403, "仅买家本人或管理员可确认收货");
        }
        if (!Objects.equals(order.getStatus(), 2)) {
            throw new BusinessException(400, "当前订单未处于待收货状态");
        }

        order.setStatus(4);
        order.setFinishTime(LocalDateTime.now());
        updateById(order);
        itemMapper.markSoldOutIfEmpty(order.getItemId());
        notificationService.send(order.getSellerId(), "ORDER", "买家已确认收货，交易完成",
                "你的商品「" + order.getItemTitle() + "」（订单 " + order.getOrderNo() + "）买家已确认收货",
                order.getOrderNo());
        return toVO(order);
    }

    @Override
    public int closeExpiredOrders() {
        List<Order> expiredList = list(Wrappers.<Order>lambdaQuery()
                .eq(Order::getStatus, 0)
                .lt(Order::getExpireTime, LocalDateTime.now())
                .last("LIMIT 50"));
        int closed = 0;
        for (Order order : expiredList) {
            try {
                doCancelAndRefund(order, "支付超时系统自动关闭订单");
                closed++;
            } catch (Exception e) {
                log.error("自动关闭超时订单失败 orderNo={}", order.getOrderNo(), e);
            }
        }
        return closed;
    }

    private void doCancelAndRefund(Order order, String cancelReason) {
        LocalDateTime now = LocalDateTime.now();

        // 兜底核实：若本地显示未支付但已发起过支付宝付款，取消前先向支付宝查单，防止“已扣款未同步”漏退款
        if (Objects.equals(order.getPayStatus(), 0)
                && StringUtils.hasText(order.getPayOutTradeNo())
                && alipayProperties.isConfigured()) {
            AlipayTradeQueryResponse tradeResp = alipayGatewayClient.queryTrade(order.getPayOutTradeNo());
            if (tradeResp != null && tradeResp.isSuccess()
                    && ("TRADE_SUCCESS".equals(tradeResp.getTradeStatus())
                    || "TRADE_FINISHED".equals(tradeResp.getTradeStatus()))) {
                order.setPayStatus(1);
                order.setPayTradeNo(tradeResp.getTradeNo());
                order.setPayTime(now);
                orderRefundHelper.markPayRecordSuccess(order.getPayOutTradeNo(), tradeResp.getTradeNo(), tradeResp.getBody());
                log.info("取消订单前查单发现支付宝已付款，将自动执行原路退款 orderNo={} tradeNo={}",
                        order.getOrderNo(), tradeResp.getTradeNo());
            }
        }

        if (Objects.equals(order.getPayStatus(), 1)) {
            orderRefundHelper.refundAndRecord(order, cancelReason);
        } else if (StringUtils.hasText(order.getPayOutTradeNo())) {
            alipayGatewayClient.closeTradeQuietly(order.getPayOutTradeNo());
        }

        boolean updated = update(Wrappers.<Order>lambdaUpdate()
                .eq(Order::getId, order.getId())
                .in(Order::getStatus, 0, 1)
                .set(Order::getStatus, 5)
                .set(Order::getPayStatus, order.getPayStatus())
                .set(Order::getPayTradeNo, order.getPayTradeNo())
                .set(Order::getPayTime, order.getPayTime())
                .set(Order::getRefundAmount, order.getRefundAmount())
                .set(Order::getRefundTime, order.getRefundTime())
                .set(Order::getCancelTime, now)
                .set(Order::getCancelReason, cancelReason));

        if (updated) {
            itemMapper.releaseStock(order.getItemId());
        }
    }

    private LambdaQueryWrapper<Order> buildQueryWrapper(OrderQuery query) {
        LambdaQueryWrapper<Order> wrapper = Wrappers.lambdaQuery();
        if (query != null) {
            wrapper.eq(StringUtils.hasText(query.getOrderNo()), Order::getOrderNo,
                            query.getOrderNo() != null ? query.getOrderNo().trim() : null)
                    .like(StringUtils.hasText(query.getKeyword()), Order::getItemTitle,
                            query.getKeyword() != null ? query.getKeyword().trim() : null)
                    .eq(query.getStatus() != null, Order::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(Order::getId);
        return wrapper;
    }

    private Order requireByOrderNo(String orderNo) {
        Order order = getOne(Wrappers.<Order>lambdaQuery().eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        return order;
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

    private String generateOrderNo(LocalDateTime now) {
        return "ORD" + now.format(ORDER_NO_FMT) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private OrderVO toVO(Order order) {
        return toVOPage(new Page<Order>(1, 1, 1).setRecords(List.of(order))).getRecords().get(0);
    }

    private IPage<OrderVO> toVOPage(IPage<Order> orderPage) {
        Page<OrderVO> voPage = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        List<Order> records = orderPage.getRecords();
        if (records.isEmpty()) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        Set<Long> userIds = new HashSet<>();
        for (Order o : records) {
            if (o.getBuyerId() != null) {
                userIds.add(o.getBuyerId());
            }
            if (o.getSellerId() != null) {
                userIds.add(o.getSellerId());
            }
        }
        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap() :
                userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        List<OrderVO> voList = records.stream().map(order -> {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(order, vo);
            User buyer = userMap.get(order.getBuyerId());
            if (buyer != null) {
                vo.setBuyerNickname(StringUtils.hasText(buyer.getNickname()) ? buyer.getNickname() : buyer.getUsername());
                vo.setBuyerAvatar(buyer.getAvatar());
            }
            User seller = userMap.get(order.getSellerId());
            if (seller != null) {
                vo.setSellerNickname(StringUtils.hasText(seller.getNickname()) ? seller.getNickname() : seller.getUsername());
                vo.setSellerAvatar(seller.getAvatar());
            }
            vo.setNeedPay(Objects.equals(order.getStatus(), 0) && Objects.equals(order.getPayStatus(), 0));
            return vo;
        }).toList();

        voPage.setRecords(voList);
        return voPage;
    }
}
