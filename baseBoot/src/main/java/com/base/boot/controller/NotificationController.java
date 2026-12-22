package com.base.boot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.common.Result;
import com.base.boot.entity.Notification;
import com.base.boot.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@Tag(name = "站内消息通知", description = "未读红点计数、消息列表与一键已读")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/unread-count")
    @Operation(summary = "查询当前用户未读消息数（右上角铃铛红点）")
    public Result<Long> unreadCount(@AuthenticationPrincipal UserDetails userDetails) {
        return Result.ok(notificationService.countUnread(userDetails.getUsername()));
    }

    @GetMapping
    @Operation(summary = "分页查询我的站内消息（可传 isRead=0 只看未读）")
    public Result<IPage<Notification>> list(@AuthenticationPrincipal UserDetails userDetails,
                                            @RequestParam(defaultValue = "1") Integer page,
                                            @RequestParam(defaultValue = "10") Integer size,
                                            @RequestParam(required = false) Integer isRead) {
        return Result.ok(notificationService.pageMyNotifications(userDetails.getUsername(), isRead,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "将单条消息标为已读")
    public Result<Boolean> markRead(@AuthenticationPrincipal UserDetails userDetails,
                                    @PathVariable Long id) {
        return Result.ok(notificationService.markRead(userDetails.getUsername(), id));
    }

    @PutMapping("/read-all")
    @Operation(summary = "一键全部标为已读")
    public Result<Boolean> markAllRead(@AuthenticationPrincipal UserDetails userDetails) {
        return Result.ok(notificationService.markAllRead(userDetails.getUsername()));
    }
}
