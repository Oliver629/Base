package com.base.boot.service;

import com.base.boot.vo.EmailCodeVO;

public interface EmailCodeService {

    /** 校验并标准化安徽大学教育邮箱（转小写并检查 @ahu.edu.cn 后缀）。 */
    String normalizeAndValidateSchoolEmail(String rawEmail);

    /** 发送注册验证码（当前支持开发模拟模式，后续接入 SMTP 仅改实现类即可）。 */
    EmailCodeVO sendRegisterCode(String rawEmail);

    /** 校验注册验证码并在成功后使其立即失效。 */
    void verifyRegisterCode(String normalizedEmail, String code);

    /** 发送重置密码验证码。 */
    EmailCodeVO sendResetPasswordCode(String normalizedEmail);

    /** 校验重置密码验证码并在成功后使其立即失效。 */
    void verifyResetPasswordCode(String normalizedEmail, String code);
}
