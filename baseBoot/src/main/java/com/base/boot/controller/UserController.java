package com.base.boot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.common.Result;
import com.base.boot.dto.UserQuery;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.service.UserService;
import com.base.boot.vo.UserPublicVO;
import com.base.boot.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "演示 RBAC：普通用户没有这些权限")
public class UserController {

    private final UserService userService;

    @GetMapping("/{id}/public")
    @Operation(summary = "查询用户公开主页信息与信用统计（游客可访问）")
    public Result<UserPublicVO> publicProfile(@PathVariable Long id) {
        return Result.ok(userService.getPublicProfile(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('system:user:list')")
    @Operation(summary = "分页查询用户")
    public Result<IPage<UserVO>> list(@RequestParam(defaultValue = "1") Integer page,
                                      @RequestParam(defaultValue = "10") Integer size,
                                      UserQuery query) {
        int current = Math.max(page, 1);
        int pageSize = Math.max(size, 1);
        return Result.ok(userService.pageUsers(query, new Page<>(current, pageSize)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:edit')")
    @Operation(summary = "编辑用户基础信息（不允许改密码）")
    public Result<Boolean> update(@PathVariable Long id, @RequestBody User body) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setNickname(body.getNickname());
        user.setEmail(body.getEmail());
        user.setPhone(body.getPhone());
        if (body.getStatus() != null) {
            user.setStatus(body.getStatus());
        }
        return Result.ok(userService.updateById(user));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('system:user:edit')")
    @Operation(summary = "启用/停用用户")
    public Result<Boolean> updateStatus(@PathVariable Long id,
                                        @RequestParam Integer status) {
        return Result.ok(userService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:delete')")
    @Operation(summary = "删除用户（逻辑删除）")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.ok(userService.removeById(id));
    }
}
