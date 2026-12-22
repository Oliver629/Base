package com.base.boot.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 单条私信视图对象。 */
@Data
public class PrivateMessageVO {

    private Long id;
    private Long senderId;
    private String senderNickname;
    private String senderAvatar;
    private Long receiverId;
    private Long itemId;
    private String itemTitle;
    private String itemCover;
    private BigDecimal itemPrice;
    private String content;
    private Integer isRead;
    private Boolean isMine;
    private LocalDateTime createTime;
}
