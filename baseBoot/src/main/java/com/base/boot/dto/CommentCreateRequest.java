package com.base.boot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 发表商品留言或回复请求。 */
@Data
public class CommentCreateRequest {

    @NotNull(message = "商品 id 不能为空")
    private Long itemId;

    /** 父留言 id，一级留言不传或传 0 */
    private Long parentId;

    @NotBlank(message = "留言内容不能为空")
    @Size(max = 500, message = "留言内容不能超过 500 个字符")
    private String content;
}
