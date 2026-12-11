package com.base.boot.service;

import com.base.boot.dto.LoginRequest;
import com.base.boot.dto.RegisterRequest;
import com.base.boot.entity.Menu;
import com.base.boot.vo.LoginVO;
import com.base.boot.vo.UserInfoVO;

import java.util.List;

public interface AuthService {

    LoginVO login(LoginRequest request);

    Long register(RegisterRequest request);

    UserInfoVO getCurrentUser(String username);

    List<Menu> getMenus(String username);
}
