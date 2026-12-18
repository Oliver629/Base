package com.base.boot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 订单业务参数，对应 application.yml 的 order.* 。 */
@Data
@Component
@ConfigurationProperties(prefix = "order")
public class OrderProperties {

    /** 支付超时时间（分钟），超时未完成支付的订单自动取消 */
    private int payTimeoutMinutes = 15;
}
