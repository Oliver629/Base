package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户私信实体，对应 biz_private_message 表。 */
@Data
@TableName("biz_private_message")
public class PrivateMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long senderId;
    private Long receiverId;
    private Long itemId;
    private String content;

    /** 0=未读 1=已读 */
    private Integer isRead;

    private LocalDateTime createTime;
}
