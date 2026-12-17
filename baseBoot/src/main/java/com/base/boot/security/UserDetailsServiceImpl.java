package com.base.boot.security;

import com.base.boot.entity.User;
import com.base.boot.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** Spring Security 用户来源：查 sys_user + sys_role + sys_menu.permission。 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }
        if (user.getStatus() != null && user.getStatus() != 1) {
            throw new org.springframework.security.authentication.DisabledException("账号已被禁用");
        }

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        userMapper.selectRolesByUserId(user.getId())
                .forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getRoleCode())));
        userMapper.selectPermissionsByUserId(user.getId())
                .forEach(perm -> authorities.add(new SimpleGrantedAuthority(perm)));

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .build();
    }
}
