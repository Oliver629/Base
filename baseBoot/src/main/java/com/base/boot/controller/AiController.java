package com.base.boot.controller;

import com.base.boot.common.Result;
import com.base.boot.dto.AiChatRequest;
import com.base.boot.service.AiAgentService;
import com.base.boot.vo.AiChatResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
@Tag(name = "AI 交易助手", description = "买家找货助手 & 卖家发帖估价助手（支持 Function Calling 查询真实数据）")
public class AiController {

    private final AiAgentService aiAgentService;

    @PostMapping("/buyer/chat")
    @Operation(summary = "买家助手对话（智能找货、查卖家信誉、生成求购草稿）")
    public Result<AiChatResponse> buyerChat(@Valid @RequestBody AiChatRequest request) {
        return Result.ok(aiAgentService.chatBuyer(request));
    }

    @PostMapping("/seller/chat")
    @Operation(summary = "卖家助手对话（行情估价、匹配求购、生成商品发布草稿）")
    public Result<AiChatResponse> sellerChat(@Valid @RequestBody AiChatRequest request) {
        return Result.ok(aiAgentService.chatSeller(request));
    }
}
