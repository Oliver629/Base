package com.base.boot.service;

import com.base.boot.dto.LoginRequest;
import com.base.boot.dto.PasswordResetRequest;
import com.base.boot.dto.PasswordUpdateRequest;
import com.base.boot.dto.ProfileUpdateRequest;
import com.base.boot.dto.RegisterRequest;
import com.base.boot.entity.Menu;
import com.base.boot.vo.EmailCodeVO;
import com.base.boot.vo.LoginVO;
import com.base.boot.vo.UserInfoVO;

import java.util.List;

public interface AuthService {

    LoginVO login(LoginRequest request);

    Long register(RegisterRequest request);

    UserInfoVO getCurrentUser(String username);

    List<Menu> getMenus(String username);

    UserInfoVO updateProfile(String username, ProfileUpdateRequest request);

    boolean updatePassword(String username, PasswordUpdateRequest request);

    EmailCodeVO sendResetPasswordCode(String rawEmail);

    boolean resetPassword(PasswordResetRequest request);
}
