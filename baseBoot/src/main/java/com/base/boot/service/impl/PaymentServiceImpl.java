package com.base.boot.service.impl;

import com.alipay.api.response.AlipayTradeQueryResponse;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.base.boot.config.AlipayProperties;
import com.base.boot.entity.Order;
import com.base.boot.entity.PayRecord;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.OrderMapper;
import com.base.boot.mapper.PayRecordMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.payment.AlipayGatewayClient;
import com.base.boot.payment.OrderRefundHelper;
import com.base.boot.service.NotificationService;
import com.base.boot.service.OrderService;
import com.base.boot.service.PaymentService;
import com.base.boot.vo.OrderVO;
import com.base.boot.vo.PayInitiateVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final OrderMapper orderMapper;
    private final PayRecordMapper payRecordMapper;
    private final UserMapper userMapper;
    private final OrderService orderService;
    private final NotificationService notificationService;
    private final AlipayGatewayClient alipayGatewayClient;
    private final OrderRefundHelper orderRefundHelper;
    private final AlipayProperties alipayProperties;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayInitiateVO initiateAlipay(String username, String orderNo, String channel) {
        User buyer = requireUser(username);
        Order order = requirePayableOrderForBuyer(orderNo, buyer.getId());
        if (Objects.equals(order.getPayStatus(), 1)) {
            throw new BusinessException(400, "该订单已完成支付，请勿重复付款");
        }

        String normalizedChannel = "WAP".equalsIgnoreCase(channel) ? "WAP" : "PAGE";
        String outTradeNo = StringUtils.hasText(order.getPayOutTradeNo())
                ? order.getPayOutTradeNo()
                : "PAY" + order.getOrderNo();

        if (!StringUtils.hasText(order.getPayOutTradeNo())) {
            order.setPayOutTradeNo(outTradeNo);
            orderMapper.updateById(order);
        }

        String subject = "二手商品购买-" + order.getItemTitle();
        String formHtml = "WAP".equals(normalizedChannel)
                ? alipayGatewayClient.createWapPayForm(outTradeNo, order.getPayAmount(), subject)
                : alipayGatewayClient.createPagePayForm(outTradeNo, order.getPayAmount(), subject);

        upsertPendingRecord(order, normalizedChannel, outTradeNo, order.getPayAmount());

        PayInitiateVO vo = new PayInitiateVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setOutTradeNo(outTradeNo);
        vo.setChannel(normalizedChannel);
        vo.setPayAmount(order.getPayAmount());
        vo.setFormHtml(formHtml);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO syncOrderPaymentStatus(String username, String orderNo) {
        User currentUser = requireUser(username);
        Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery().eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!Objects.equals(order.getBuyerId(), currentUser.getId())
                && !Objects.equals(order.getSellerId(), currentUser.getId())
                && !isAdmin(currentUser.getId())) {
            throw new BusinessException(403, "无权操作该订单");
        }

        if (alipayProperties.isConfigured()) {
            syncOrderFromAlipayGateway(order);
        }
        return orderService.getDetail(username, orderNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String handleAlipayNotify(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return "failure";
        }
        if (!alipayGatewayClient.verifySignature(params)) {
            log.warn("支付宝异步通知验签失败 params={}", params);
            return "failure";
        }
        String notifyAppId = params.get("app_id");
        if (StringUtils.hasText(notifyAppId) && !Objects.equals(notifyAppId, alipayProperties.getAppId())) {
            log.warn("支付宝异步通知 app_id 不匹配 notifyAppId={}", notifyAppId);
            return "failure";
        }

        String outTradeNo = params.get("out_trade_no");
        String tradeStatus = params.get("trade_status");
        if (StringUtils.hasText(outTradeNo)
                && ("TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus))) {
            Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                    .eq(Order::getPayOutTradeNo, outTradeNo));
            if (order == null) {
                log.warn("支付回调未找到对应订单 outTradeNo={}", outTradeNo);
                return "success";
            }
            if (StringUtils.hasText(params.get("total_amount"))) {
                BigDecimal callbackAmount = new BigDecimal(params.get("total_amount"));
                if (callbackAmount.compareTo(order.getPayAmount()) != 0) {
                    log.error("支付回调金额不一致 orderNo={} expected={} actual={}",
                            order.getOrderNo(), order.getPayAmount(), callbackAmount);
                    return "failure";
                }
            }
            markOrderPaid(order, params.get("trade_no"), toJsonQuietly(params));
        }

        return "success";
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String handleAlipayReturn(Map<String, String> params) {
        String baseFrontUrl = StringUtils.hasText(alipayProperties.getFrontResultUrl())
                ? alipayProperties.getFrontResultUrl()
                : "http://localhost:5173/order/pay-result";

        if (params == null || params.isEmpty()) {
            return baseFrontUrl;
        }
        String outTradeNo = params.get("out_trade_no");
        Order order = null;
        if (StringUtils.hasText(outTradeNo)) {
            order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery().eq(Order::getPayOutTradeNo, outTradeNo));
        }

        if (order != null && alipayGatewayClient.verifySignature(params)) {
            syncOrderFromAlipayGateway(order);
        }

        if (order != null) {
            String joiner = baseFrontUrl.contains("?") ? "&" : "?";
            return baseFrontUrl + joiner + "orderNo=" + order.getOrderNo();
        }
        return baseFrontUrl;
    }

    private void syncOrderFromAlipayGateway(Order order) {
        if (Objects.equals(order.getPayStatus(), 0) && StringUtils.hasText(order.getPayOutTradeNo())) {
            AlipayTradeQueryResponse tradeResp = alipayGatewayClient.queryTrade(order.getPayOutTradeNo());
            if (tradeResp != null && tradeResp.isSuccess()
                    && ("TRADE_SUCCESS".equals(tradeResp.getTradeStatus())
                    || "TRADE_FINISHED".equals(tradeResp.getTradeStatus()))) {
                markOrderPaid(order, tradeResp.getTradeNo(), tradeResp.getBody());
                return;
            }
        }
        // 兜底：若订单此前已被取消(status=5)但支付状态为已支付(payStatus=1)，同步时自动触发补偿退款
        compensateRefundIfCancelled(order.getId());
    }

    private void markOrderPaid(Order order, String tradeNo, String rawNotify) {
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getId, order.getId())
                .eq(Order::getPayStatus, 0)
                .set(Order::getPayStatus, 1)
                .set(Order::getPayTradeNo, tradeNo)
                .set(Order::getPayTime, now));

        if (updated > 0) {
            orderRefundHelper.markPayRecordSuccess(order.getPayOutTradeNo(), tradeNo, rawNotify);
            log.info("订单支付确认成功 orderNo={} tradeNo={}", order.getOrderNo(), tradeNo);
        }

        int advanced = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, 0)
                .set(Order::getStatus, 1));

        if (advanced > 0) {
            notificationService.send(order.getSellerId(), "ORDER", "买家已付款，请尽快交付",
                    "你的商品「" + order.getItemTitle() + "」（订单 " + order.getOrderNo() + "）已付款，请及时联系买家交付",
                    order.getOrderNo());
        } else {
            compensateRefundIfCancelled(order.getId());
        }
    }

    /** 订单已取消(status=5)但已付款未退(payStatus=1)时，自动发起支付宝原路退款。 */
    private void compensateRefundIfCancelled(Long orderId) {
        Order latest = orderMapper.selectById(orderId);
        if (latest == null
                || !Objects.equals(latest.getStatus(), 5)
                || !Objects.equals(latest.getPayStatus(), 1)
                || !alipayProperties.isConfigured()) {
            return;
        }
        LocalDateTime refundTime = orderRefundHelper.refundAndRecord(latest, "订单已取消，系统自动补偿退款");
        orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getId, latest.getId())
                .eq(Order::getStatus, 5)
                .eq(Order::getPayStatus, 1)
                .set(Order::getPayStatus, 2)
                .set(Order::getRefundAmount, latest.getPayAmount())
                .set(Order::getRefundTime, refundTime));
        log.info("已取消订单自动补偿退款完成 orderNo={} refundAmount={}", latest.getOrderNo(), latest.getPayAmount());
    }

    private void upsertPendingRecord(Order order, String channel, String outBizNo, BigDecimal amount) {
        PayRecord existing = payRecordMapper.selectOne(Wrappers.<PayRecord>lambdaQuery()
                .eq(PayRecord::getOutBizNo, outBizNo));
        if (existing != null) {
            existing.setChannel(channel);
            payRecordMapper.updateById(existing);
            return;
        }
        PayRecord record = new PayRecord();
        record.setOrderId(order.getId());
        record.setOrderNo(order.getOrderNo());
        record.setBizType("PAY");
        record.setChannel(channel);
        record.setOutBizNo(outBizNo);
        record.setAmount(amount);
        record.setStatus(0);
        payRecordMapper.insert(record);
    }

    private Order requirePayableOrderForBuyer(String orderNo, Long buyerId) {
        Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery().eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!Objects.equals(order.getBuyerId(), buyerId)) {
            throw new BusinessException(403, "仅订单买家本人可发起支付");
        }
        if (!Objects.equals(order.getStatus(), 0)) {
            throw new BusinessException(400, "当前订单状态无需支付（状态码：" + order.getStatus() + "）");
        }
        if (order.getExpireTime() != null && order.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(400, "订单支付已超时，请重新下单");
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

    private String toJsonQuietly(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }
}
