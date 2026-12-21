package com.base.boot.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 注册请求（方案 A：直接使用安徽大学教育邮箱作为登录账号）。 */
@Data
public class RegisterRequest {

    @NotBlank(message = "安徽大学教育邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 64, message = "邮箱长度不能超过 64 个字符")
    private String email;

    @NotBlank(message = "邮箱验证码不能为空")
    @Size(min = 4, max = 10, message = "验证码格式不正确")
    private String code;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需在 6-64 之间")
    private String password;

    @Size(max = 64, message = "昵称不能超过 64 个字符")
    private String nickname;

    @Size(max = 32, message = "手机号不能超过 32 个字符")
    private String phone;
}
