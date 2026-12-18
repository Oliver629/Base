package com.base.boot.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 开启定时任务：用于超时未支付订单自动关闭。 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
