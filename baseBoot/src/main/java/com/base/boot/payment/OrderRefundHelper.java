package com.base.boot.payment;

import com.alipay.api.response.AlipayTradeRefundResponse;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.base.boot.entity.Order;
import com.base.boot.entity.PayRecord;
import com.base.boot.mapper.PayRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 订单原路退款与流水落库共享组件，供取消订单与回调补偿退款复用。 */
@Component
@RequiredArgsConstructor
public class OrderRefundHelper {

    private final AlipayGatewayClient alipayGatewayClient;
    private final PayRecordMapper payRecordMapper;

    /** 调用支付宝原路全额退款并记录 REFUND 流水，返回退款完成时间。 */
    public LocalDateTime refundAndRecord(Order order, String reason) {
        String refundReqNo = "REF" + order.getOrderNo();
        AlipayTradeRefundResponse resp = alipayGatewayClient.refundTrade(
                order.getPayOutTradeNo(),
                order.getPayTradeNo(),
                refundReqNo,
                order.getPayAmount(),
                reason);
        saveRecord(order, "REFUND", refundReqNo, resp.getTradeNo(), order.getPayAmount(), resp.getBody());
        LocalDateTime now = LocalDateTime.now();
        order.setPayStatus(2);
        order.setRefundAmount(order.getPayAmount());
        order.setRefundTime(now);
        return now;
    }

    /** 将处理中的支付流水标记为成功（供取消前主动查单核实已付款时补录流水）。 */
    public void markPayRecordSuccess(String outTradeNo, String alipayTradeNo, String rawBody) {
        if (!StringUtils.hasText(outTradeNo)) {
            return;
        }
        payRecordMapper.update(null, Wrappers.<PayRecord>lambdaUpdate()
                .eq(PayRecord::getOutBizNo, outTradeNo)
                .set(PayRecord::getAlipayNo, alipayTradeNo)
                .set(PayRecord::getStatus, 1)
                .set(PayRecord::getNotifyData, rawBody));
    }

    private void saveRecord(Order order, String bizType, String outBizNo, String alipayNo, BigDecimal amount, String rawBody) {
        PayRecord existing = payRecordMapper.selectOne(Wrappers.<PayRecord>lambdaQuery()
                .eq(PayRecord::getOutBizNo, outBizNo));
        if (existing != null) {
            existing.setAlipayNo(alipayNo);
            existing.setStatus(1);
            existing.setNotifyData(rawBody);
            payRecordMapper.updateById(existing);
            return;
        }
        PayRecord record = new PayRecord();
        record.setOrderId(order.getId());
        record.setOrderNo(order.getOrderNo());
        record.setBizType(bizType);
        record.setOutBizNo(outBizNo);
        record.setAlipayNo(alipayNo);
        record.setAmount(amount);
        record.setStatus(1);
        record.setNotifyData(rawBody);
        payRecordMapper.insert(record);
    }
}
