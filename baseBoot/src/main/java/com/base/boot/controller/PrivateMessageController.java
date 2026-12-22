package com.base.boot.controller;

import com.base.boot.common.Result;
import com.base.boot.dto.PrivateMessageSendRequest;
import com.base.boot.service.PrivateMessageService;
import com.base.boot.vo.ConversationVO;
import com.base.boot.vo.PrivateChatVO;
import com.base.boot.vo.PrivateMessageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
@Tag(name = "用户私信", description = "1对1私信（对方回复前限发1条）、会话列表与未读计数")
public class PrivateMessageController {

    private final PrivateMessageService privateMessageService;

    @PostMapping
    @Operation(summary = "发送私信（对方回复前最多只能发送 1 条）")
    public Result<PrivateMessageVO> send(@AuthenticationPrincipal UserDetails userDetails,
                                         @Valid @RequestBody PrivateMessageSendRequest request) {
        return Result.ok(privateMessageService.send(userDetails.getUsername(), request));
    }

    @GetMapping("/conversations")
    @Operation(summary = "查询我的私信会话列表")
    public Result<List<ConversationVO>> conversations(@AuthenticationPrincipal UserDetails userDetails) {
        return Result.ok(privateMessageService.listConversations(userDetails.getUsername()));
    }

    @GetMapping("/with/{peerUserId}")
    @Operation(summary = "查看与指定用户的私信记录（自动将对方消息标为已读）")
    public Result<PrivateChatVO> chatWith(@AuthenticationPrincipal UserDetails userDetails,
                                          @PathVariable Long peerUserId) {
        return Result.ok(privateMessageService.getChatWith(userDetails.getUsername(), peerUserId));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "查询未读私信总条数")
    public Result<Long> unreadCount(@AuthenticationPrincipal UserDetails userDetails) {
        return Result.ok(privateMessageService.countUnread(userDetails.getUsername()));
    }
}
