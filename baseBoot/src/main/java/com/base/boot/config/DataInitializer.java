package com.base.boot.config;

import com.base.boot.entity.Role;
import com.base.boot.entity.User;
import com.base.boot.mapper.RoleMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 首次启动自动创建 admin/user 测试账号，密码统一为 123456。
 * 用 Java 编码 BCrypt，避免在 SQL 里硬编码哈希串，后续改密码也不会对不上。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(String... args) {
        ensureUser("admin", "系统管理员", "ADMIN");
        ensureUser("user", "普通用户", "USER");
        log.info("baseBoot 初始化完成：测试账号 admin/123456、user/123456");
    }

    private void ensureUser(String username, String nickname, String roleCode) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode("123456"));
            user.setNickname(nickname);
            user.setStatus(1);
            userMapper.insert(user);
        }

        Role role = roleMapper.selectByCode(roleCode);
        if (role != null) {
            userRoleMapper.bind(user.getId(), role.getId());
        }
    }
}
