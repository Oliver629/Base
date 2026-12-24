package com.base.boot.service;

import com.base.boot.dto.AiChatRequest;
import com.base.boot.vo.AiChatResponse;

/** 校园二手交易 AI Agent 服务（买家助手 + 卖家助手）。 */
public interface AiAgentService {

    AiChatResponse chatBuyer(AiChatRequest request);

    AiChatResponse chatSeller(AiChatRequest request);
}
