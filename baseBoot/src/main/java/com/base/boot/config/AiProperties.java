package com.base.boot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** AI 大模型助手配置（兼容 OpenAI Chat Completions 协议）。 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /** API 基础地址（例如 https://api.deepseek.com/v1） */
    private String baseUrl = "https://api.deepseek.com/v1";

    /** 大模型 API Key */
    private String apiKey = "";

    /** 模型名称（例如 deepseek-chat / qwen-plus / glm-4-flash） */
    private String model = "deepseek-chat";

    /** 单次请求超时秒数 */
    private int timeoutSeconds = 45;
}
