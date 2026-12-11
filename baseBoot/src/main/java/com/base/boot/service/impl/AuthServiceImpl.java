package com.base.boot.service.impl;

import com.base.boot.dto.LoginRequest;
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
import com.base.boot.service.UserService;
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
        if (userMapper.selectByUsername(request.getUsername()) != null) {
            throw new BusinessException(400, "用户名已存在");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname()) ? request.getNickname() : request.getUsername());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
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
}
