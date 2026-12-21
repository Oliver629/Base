package com.base.boot.service.impl;

import com.base.boot.config.AuthEmailProperties;
import com.base.boot.exception.BusinessException;
import com.base.boot.service.EmailCodeService;
import com.base.boot.vo.EmailCodeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 校园邮箱验证码服务（支持注册与忘记密码两个独立场景）。
 * 当前支持 mock 模式（打印控制台日志并返回调试验证码）；接入真实 SMTP 邮件发送时只需替换 sendCode 中的发送逻辑。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailCodeServiceImpl implements EmailCodeService {

    private static final String SCENE_REGISTER = "REGISTER";
    private static final String SCENE_RESET_PASSWORD = "RESET_PASSWORD";

    private final AuthEmailProperties properties;

    private final Map<String, CodeEntry> codeStore = new ConcurrentHashMap<>();

    @Override
    public String normalizeAndValidateSchoolEmail(String rawEmail) {
        if (!StringUtils.hasText(rawEmail)) {
            throw new BusinessException(400, "教育邮箱不能为空");
        }
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        String requiredSuffix = "@" + properties.getAllowedDomain().trim().toLowerCase(Locale.ROOT);
        if (!email.endsWith(requiredSuffix) || email.length() <= requiredSuffix.length()) {
            throw new BusinessException(400, "仅支持安徽大学教育邮箱（" + requiredSuffix + "）");
        }
        return email;
    }

    @Override
    public EmailCodeVO sendRegisterCode(String rawEmail) {
        return sendCode(SCENE_REGISTER, normalizeAndValidateSchoolEmail(rawEmail));
    }

    @Override
    public void verifyRegisterCode(String normalizedEmail, String code) {
        verifyCode(SCENE_REGISTER, normalizedEmail, code);
    }

    @Override
    public EmailCodeVO sendResetPasswordCode(String normalizedEmail) {
        return sendCode(SCENE_RESET_PASSWORD, normalizedEmail);
    }

    @Override
    public void verifyResetPasswordCode(String normalizedEmail, String code) {
        verifyCode(SCENE_RESET_PASSWORD, normalizedEmail, code);
    }

    private EmailCodeVO sendCode(String scene, String email) {
        String key = buildKey(scene, email);
        LocalDateTime now = LocalDateTime.now();

        CodeEntry existing = codeStore.get(key);
        if (existing != null && existing.lastSentAt.plusSeconds(properties.getCooldownSeconds()).isAfter(now)) {
            throw new BusinessException(400, "发送过于频繁，请 " + properties.getCooldownSeconds() + " 秒后再试");
        }

        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        codeStore.put(key, new CodeEntry(code, now.plusMinutes(properties.getExpireMinutes()), now));

        if (properties.isMock()) {
            log.info("【模拟安大邮箱验证码-{}】收件箱={}，验证码={}（{}分钟内有效）",
                    scene, email, code, properties.getExpireMinutes());
            return new EmailCodeVO(true, code, properties.getExpireMinutes(), properties.getCooldownSeconds());
        }

        // 预留真实邮件发送入口（接入 spring-boot-starter-mail 后在此调用 JavaMailSender）
        throw new BusinessException(500, "暂未配置真实邮件服务器（SMTP），请先保持 auth.email-code.mock=true");
    }

    private void verifyCode(String scene, String normalizedEmail, String code) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(400, "请输入邮箱验证码");
        }
        String key = buildKey(scene, normalizedEmail);
        CodeEntry entry = codeStore.get(key);
        if (entry == null) {
            throw new BusinessException(400, "请先获取邮箱验证码");
        }
        if (entry.expireAt.isBefore(LocalDateTime.now())) {
            codeStore.remove(key);
            throw new BusinessException(400, "邮箱验证码已过期，请重新获取");
        }
        if (!entry.code.equals(code.trim())) {
            throw new BusinessException(400, "邮箱验证码不正确");
        }
        codeStore.remove(key);
    }

    private String buildKey(String scene, String email) {
        return scene + ":" + email;
    }

    private record CodeEntry(String code, LocalDateTime expireAt, LocalDateTime lastSentAt) {
    }
}
