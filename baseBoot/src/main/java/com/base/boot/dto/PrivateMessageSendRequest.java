package com.base.boot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 发送私信请求。 */
@Data
public class PrivateMessageSendRequest {

    @NotNull(message = "接收方用户 id 不能为空")
    private Long receiverId;

    /** 关联商品 id（可选，从商品详情页点私信卖家时可传入） */
    private Long itemId;

    @NotBlank(message = "私信内容不能为空")
    @Size(max = 500, message = "私信内容不能超过 500 个字符")
    private String content;
}
