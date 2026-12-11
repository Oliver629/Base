package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.dto.UserQuery;
import com.base.boot.entity.Role;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.UserMapper;
import com.base.boot.service.UserService;
import com.base.boot.vo.UserInfoVO;
import com.base.boot.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserMapper userMapper;

    @Override
    public User getByUsername(String username) {
        return userMapper.selectByUsername(username);
    }

    @Override
    public UserInfoVO getUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        UserInfoVO vo = new UserInfoVO();
        BeanUtils.copyProperties(user, vo);
        vo.setRoles(userMapper.selectRolesByUserId(userId).stream()
                .map(Role::getRoleCode)
                .toList());
        vo.setPermissions(userMapper.selectPermissionsByUserId(userId));
        vo.setMenus(userMapper.selectMenusByUserId(userId));
        return vo;
    }

    @Override
    public IPage<UserVO> pageUsers(UserQuery query, Page<User> page) {
        LambdaQueryWrapper<User> wrapper = Wrappers.lambdaQuery();
        wrapper.like(StringUtils.hasText(query.getUsername()), User::getUsername, query.getUsername())
                .like(StringUtils.hasText(query.getNickname()), User::getNickname, query.getNickname())
                .eq(query.getStatus() != null, User::getStatus, query.getStatus())
                .select(User.class, info -> !"password".equals(info.getColumn()))
                .orderByDesc(User::getId);

        IPage<User> result = userMapper.selectPage(page, wrapper);
        Page<UserVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<UserVO> records = result.getRecords().stream().map(this::toVO).toList();
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public boolean updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "状态只能是 0 或 1");
        }
        User user = new User();
        user.setId(id);
        user.setStatus(status);
        return userMapper.updateById(user) > 0;
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        vo.setRoles(userMapper.selectRolesByUserId(user.getId()).stream()
                .map(Role::getRoleCode)
                .toList());
        return vo;
    }
}
