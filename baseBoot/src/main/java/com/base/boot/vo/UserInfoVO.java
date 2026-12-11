package com.base.boot.vo;

import com.base.boot.entity.Menu;
import lombok.Data;

import java.util.List;

/** 当前登录用户信息：前端据此渲染头像、角色、按钮权限和动态菜单。 */
@Data
public class UserInfoVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String email;
    private String phone;

    private List<String> roles;
    private List<String> permissions;
    private List<Menu> menus;
}
