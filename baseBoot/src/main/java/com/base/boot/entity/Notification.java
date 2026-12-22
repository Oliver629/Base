package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 站内消息通知实体，对应 biz_notification 表。 */
@Data
@TableName("biz_notification")
public class Notification {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** COMMENT=留言回复 ORDER=订单动态 */
    private String type;

    private String title;
    private String content;

    /** 关联业务 id（商品 id 或订单号），前端可据此点击跳转 */
    private String bizId;

    /** 0=未读 1=已读 */
    private Integer isRead;

    private LocalDateTime createTime;
}
