package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.base.boot.dto.LoginRequest;
import com.base.boot.dto.PasswordResetRequest;
import com.base.boot.dto.PasswordUpdateRequest;
import com.base.boot.dto.ProfileUpdateRequest;
import com.base.boot.dto.RegisterRequest;
import com.base.boot.entity.Menu;
import com.base.boot.entity.Role;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.RoleMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.mapper.UserRoleMapper;
import com.base.boot.security.JwtUtil;
import com.base.boot.service.AuthService;
import com.base.boot.service.EmailCodeService;
import com.base.boot.service.UserService;
import com.base.boot.vo.EmailCodeVO;
import com.base.boot.vo.LoginVO;
import com.base.boot.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserService userService;
    private final EmailCodeService emailCodeService;

    @Value("${jwt.expiration}")
    private long expiration;

    @Override
    public LoginVO login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        UserDetails principal = (UserDetails) authentication.getPrincipal();
        String token = jwtUtil.generateToken(principal);
        return new LoginVO(token, "Bearer", expiration);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterRequest request) {
        String email = emailCodeService.normalizeAndValidateSchoolEmail(request.getEmail());
        emailCodeService.verifyRegisterCode(email, request.getCode());

        if (userMapper.selectByUsername(email) != null
                || userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getEmail, email)) > 0) {
            throw new BusinessException(400, "该安大教育邮箱已注册，请直接登录");
        }

        String defaultNickname = email.substring(0, email.indexOf('@'));
        User user = new User();
        user.setUsername(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname()) ? request.getNickname().trim() : defaultNickname);
        user.setEmail(email);
        user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : null);
        user.setStatus(1);
        userMapper.insert(user);

        // 默认赋予普通用户角色；ADMIN 角色由 SQL 初始化，不会通过注册获得
        Role defaultRole = roleMapper.selectByCode("USER");
        if (defaultRole != null) {
            userRoleMapper.bind(user.getId(), defaultRole.getId());
        }
        return user.getId();
    }

    @Override
    public UserInfoVO getCurrentUser(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return userService.getUserInfo(user.getId());
    }

    @Override
    public List<Menu> getMenus(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            return List.of();
        }
        return userMapper.selectMenusByUserId(user.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserInfoVO updateProfile(String username, ProfileUpdateRequest request) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        user.setNickname(request.getNickname().trim());
        user.setAvatar(StringUtils.hasText(request.getAvatar()) ? request.getAvatar().trim() : null);
        user.setEmail(StringUtils.hasText(request.getEmail()) ? request.getEmail().trim() : null);
        user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : null);
        userMapper.updateById(user);
        return userService.getUserInfo(user.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePassword(String username, PasswordUpdateRequest request) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(400, "原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException(400, "新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        return userMapper.updateById(user) > 0;
    }

    @Override
    public EmailCodeVO sendResetPasswordCode(String rawEmail) {
        String email = emailCodeService.normalizeAndValidateSchoolEmail(rawEmail);
        requireActiveUserByEmail(email);
        return emailCodeService.sendResetPasswordCode(email);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean resetPassword(PasswordResetRequest request) {
        String email = emailCodeService.normalizeAndValidateSchoolEmail(request.getEmail());
        User user = requireActiveUserByEmail(email);
        emailCodeService.verifyResetPasswordCode(email, request.getCode());
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        return userMapper.updateById(user) > 0;
    }

    private User requireActiveUserByEmail(String normalizedEmail) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getEmail, normalizedEmail)
                .or()
                .eq(User::getUsername, normalizedEmail)
                .last("LIMIT 1"));
        if (user == null) {
            throw new BusinessException(404, "该安大邮箱尚未注册");
        }
        if (user.getStatus() != null && user.getStatus() != 1) {
            throw new BusinessException(403, "账号已被停用，请联系管理员");
        }
        return user;
    }
}
