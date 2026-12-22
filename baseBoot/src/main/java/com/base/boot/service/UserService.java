package com.base.boot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.UserQuery;
import com.base.boot.entity.User;
import com.base.boot.vo.UserInfoVO;
import com.base.boot.vo.UserPublicVO;
import com.base.boot.vo.UserVO;

public interface UserService extends IService<User> {

    User getByUsername(String username);

    /** 当前用户信息：含角色、权限、菜单，供前端动态路由使用。 */
    UserInfoVO getUserInfo(Long userId);

    /** 分页查询，返回的 VO 不含 password。 */
    IPage<UserVO> pageUsers(UserQuery query, Page<User> page);

    boolean updateStatus(Long id, Integer status);

    /** 查询指定用户的公开主页信息与交易信用统计（游客可访问）。 */
    UserPublicVO getPublicProfile(Long userId);
}
