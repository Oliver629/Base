package com.base.boot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 校园邮箱注册与验证码配置，对应 application.yml 的 auth.email-code.* 。 */
@Data
@Component
@ConfigurationProperties(prefix = "auth.email-code")
public class AuthEmailProperties {

    /** 允许注册的教育邮箱后缀（默认 ahu.edu.cn） */
    private String allowedDomain = "ahu.edu.cn";

    /** 是否开启模拟模式（开发阶段打印日志并返回调试码，正式接 SMTP 后关闭） */
    private boolean mock = true;

    /** 验证码有效分钟数 */
    private int expireMinutes = 5;

    /** 同一邮箱重复发送冷却秒数 */
    private int cooldownSeconds = 60;
}
