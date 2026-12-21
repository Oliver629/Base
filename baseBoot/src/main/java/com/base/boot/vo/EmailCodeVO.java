package com.base.boot.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 发送邮箱验证码响应。mock=true 时会附带调试验证码，接入真实邮件服务后 mockCode 为 null。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmailCodeVO {

    private Boolean mock;
    private String mockCode;
    private Integer expireMinutes;
    private Integer cooldownSeconds;
}
