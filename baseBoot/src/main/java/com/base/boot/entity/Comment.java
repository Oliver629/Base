package com.base.boot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 商品留言咨询实体，对应 biz_comment 表。 */
@Data
@TableName("biz_comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long itemId;
    private Long userId;

    /** 父留言 id，0 表示一级留言 */
    private Long parentId;

    private String content;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createTime;
}
