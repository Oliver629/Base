package com.base.boot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** AI 助手对话请求。 */
@Data
public class AiChatRequest {

    @NotBlank(message = "请输入你要咨询的内容")
    @Size(max = 1000, message = "单次提问不能超过 1000 个字符")
    private String message;

    /** 可选：历史对话上下文（前端可传最近几轮，role 为 user 或 assistant） */
    private List<AiHistoryMessage> history;

    @Data
    public static class AiHistoryMessage {
        private String role;
        private String content;
    }
}
