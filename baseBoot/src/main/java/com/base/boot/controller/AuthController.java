package com.base.boot.controller;

import com.base.boot.common.Result;
import com.base.boot.dto.LoginRequest;
import com.base.boot.dto.RegisterRequest;
import com.base.boot.entity.Menu;
import com.base.boot.service.AuthService;
import com.base.boot.vo.LoginVO;
import com.base.boot.vo.UserInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "认证", description = "登录、注册、当前用户信息、动态菜单")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "登录，返回 JWT")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @PostMapping("/register")
    @Operation(summary = "注册，默认赋予 USER 角色")
    public Result<Long> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前登录用户信息（含角色/权限/菜单）")
    public Result<UserInfoVO> me(@AuthenticationPrincipal UserDetails userDetails) {
        return Result.ok(authService.getCurrentUser(userDetails.getUsername()));
    }

    @GetMapping("/menus")
    @Operation(summary = "获取当前用户可见菜单")
    public Result<List<Menu>> menus(@AuthenticationPrincipal UserDetails userDetails) {
        return Result.ok(authService.getMenus(userDetails.getUsername()));
    }

    @PostMapping("/logout")
    @Operation(summary = "退出（无状态 JWT，前端删除本地 token 即可）")
    public Result<Void> logout() {
        return Result.ok();
    }
}
