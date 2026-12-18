package com.base.boot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** 支付宝配置，对应 application.yml 的 alipay.* 。 */
@Data
@Component
@ConfigurationProperties(prefix = "alipay")
public class AlipayProperties {

    private String appId;
    private String privateKey;
    private String alipayPublicKey;
    private String gateway;
    private String notifyUrl;
    private String returnUrl;
    private String frontResultUrl;

    private String signType = "RSA2";
    private String charset = "UTF-8";
    private String format = "json";

    /** 三个关键参数都填了才算配置完成；没配时不影响项目启动，只在调用支付时报错。 */
    public boolean isConfigured() {
        return StringUtils.hasText(appId)
                && StringUtils.hasText(privateKey)
                && StringUtils.hasText(alipayPublicKey);
    }
}
