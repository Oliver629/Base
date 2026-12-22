package com.base.boot.vo;

import lombok.Data;

import java.util.List;

/** 与某位用户的私信聊天窗口数据。 */
@Data
public class PrivateChatVO {

    private Long peerUserId;
    private String peerNickname;
    private String peerAvatar;

    /** 当前我是否还能继续发送（false 表示我已发过 1 条且对方尚未回复） */
    private Boolean canSend;

    /** 提示文案（例如“对方回复前仅可发送 1 条私信”） */
    private String sendTip;

    private List<PrivateMessageVO> messages;
}
