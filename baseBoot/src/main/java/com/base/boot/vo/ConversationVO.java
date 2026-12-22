package com.base.boot.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 私信会话列表项。 */
@Data
public class ConversationVO {

    private Long peerUserId;
    private String peerNickname;
    private String peerAvatar;

    private String lastContent;
    private LocalDateTime lastTime;

    /** 对方发给我的未读消息数 */
    private Long unreadCount;

    /** 当前我是否还能继续向对方发送私信（对方回复前仅可发 1 条） */
    private Boolean canSend;
}
