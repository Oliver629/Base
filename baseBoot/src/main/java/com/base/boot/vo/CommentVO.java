package com.base.boot.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 商品留言视图对象（二级树形结构：一级留言 + replies 回复列表）。 */
@Data
public class CommentVO {

    private Long id;
    private Long itemId;
    private Long userId;
    private String userNickname;
    private String userAvatar;

    /** 是否为该商品卖家本人发言（前端可据此高亮显示“卖家”标签） */
    private Boolean isSeller;

    private Long parentId;
    private String content;
    private LocalDateTime createTime;

    private List<CommentVO> replies;
}
