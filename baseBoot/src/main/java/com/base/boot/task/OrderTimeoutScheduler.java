package com.base.boot.task;

import com.base.boot.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 定时扫描超时未完成支付的订单，自动关闭并释放锁定的商品库存。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutScheduler {

    private final OrderService orderService;

    @Scheduled(initialDelay = 60000, fixedDelay = 60000)
    public void scanAndCloseExpiredOrders() {
        try {
            int closed = orderService.closeExpiredOrders();
            if (closed > 0) {
                log.info("定时任务已自动关闭超时未支付订单 {} 笔", closed);
            }
        } catch (Exception e) {
            log.warn("扫描超时订单异常（请确认已执行 sql/biz_order_payment.sql）：{}", e.getMessage());
        }
    }
}
