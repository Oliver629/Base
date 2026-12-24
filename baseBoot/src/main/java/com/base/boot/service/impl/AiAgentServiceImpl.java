package com.base.boot.service.impl;

import com.base.boot.config.AiProperties;
import com.base.boot.dto.AiChatRequest;
import com.base.boot.exception.BusinessException;
import com.base.boot.service.AiAgentService;
import com.base.boot.service.ai.AiToolExecutor;
import com.base.boot.vo.AiChatResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiAgentServiceImpl implements AiAgentService {

    private static final int MAX_TOOL_ROUNDS = 4;
    private static final int MAX_HISTORY_MESSAGES = 10;

    private static final String BUYER_SYSTEM_PROMPT = """
            你是安徽大学校园二手闲置交易平台的「AI 买家助手」。
            你的职责：
            1. 听懂买家的自然语言需求（商品类型、预算、成色、校内交接地点等），优先调用 list_categories 和 search_items 查询真实在售商品。
            2. 如果查到了候选商品，尽量再调用 get_seller_credit 核实卖家好评率、星级与校园邮箱认证情况，帮助买家挑选最靠谱的卖家。
            3. 严禁编造不存在的商品 ID、价格或卖家信息；只推荐工具返回过的真实商品。
            4. 如果广场没有符合条件的好物，或买家明确表示想发求购，主动调用 build_wanted_draft 为其生成规范的求购草稿（不填价格则留空表示“价格私聊”），并提示用户确认后发布。
            回答请简洁友好、分点清晰，金额使用人民币元（¥）。
            """;

    private static final String SELLER_SYSTEM_PROMPT = """
            你是安徽大学校园二手闲置交易平台的「AI 卖家助手」。
            你的职责：
            1. 帮助卖家分析合理定价并撰写吸引人的商品描述：先调用 list_categories 与 query_market_prices 查询同类在售/已售样本行情，再给出建议定价区间与原因。
            2. 同时调用 search_matching_wanted 看看求购广场上有没有同学正在求购同类物品，如果有，主动提示卖家可以直接去对应求购帖报价。
            3. 当卖家提供了物品名称、成色或想直接发帖时，调用 build_item_draft 生成规范的商品发布草稿（标题简洁有卖点，描述包含成色、配件、建议校内交接方式），并提醒用户补充实物照片后确认发布。
            4. 严禁编造不存在的求购帖 ID 或行情数据。
            回答请简洁友好、分点清晰。
            """;

    private final AiProperties aiProperties;
    private final AiToolExecutor toolExecutor;
    private final ObjectMapper objectMapper;

    @Override
    public AiChatResponse chatBuyer(AiChatRequest request) {
        return runAgentLoop(BUYER_SYSTEM_PROMPT, toolExecutor.buyerTools(), request);
    }

    @Override
    public AiChatResponse chatSeller(AiChatRequest request) {
        return runAgentLoop(SELLER_SYSTEM_PROMPT, toolExecutor.sellerTools(), request);
    }

    private AiChatResponse runAgentLoop(String systemPrompt, List<Map<String, Object>> tools, AiChatRequest request) {
        if (!StringUtils.hasText(aiProperties.getApiKey())) {
            throw new BusinessException(503, "AI 助手尚未配置 API Key，请在环境变量 AI_API_KEY 或 application.yml 的 ai.api-key 中填入密钥");
        }

        List<Map<String, Object>> messages = buildInitialMessages(systemPrompt, request);
        AiToolExecutor.TurnContext ctx = new AiToolExecutor.TurnContext();
        RestClient client = buildRestClient();

        String finalReply = "抱歉，我暂时没有整理出有效答复，请换个问法再试试。";

        for (int round = 0; round <= MAX_TOOL_ROUNDS; round++) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", aiProperties.getModel());
            body.put("messages", messages);
            body.put("tools", tools);
            body.put("tool_choice", "auto");
            body.put("temperature", 0.4);

            JsonNode root = callChatCompletions(client, body);
            JsonNode choiceMessage = root.path("choices").path(0).path("message");
            if (choiceMessage.isMissingNode()) {
                throw new BusinessException(502, "大模型返回格式异常，请稍后重试");
            }

            JsonNode toolCalls = choiceMessage.path("tool_calls");
            if (toolCalls.isArray() && !toolCalls.isEmpty() && round < MAX_TOOL_ROUNDS) {
                Map<String, Object> assistantMsg = new LinkedHashMap<>();
                assistantMsg.put("role", "assistant");
                assistantMsg.put("content", choiceMessage.path("content").isNull() ? "" : choiceMessage.path("content").asText(""));
                assistantMsg.put("tool_calls", objectMapper.convertValue(toolCalls, List.class));
                messages.add(assistantMsg);

                for (JsonNode tc : toolCalls) {
                    String callId = tc.path("id").asText();
                    String fnName = tc.path("function").path("name").asText();
                    String fnArgs = tc.path("function").path("arguments").asText("");
                    String toolResult = toolExecutor.execute(fnName, fnArgs, ctx);

                    Map<String, Object> toolMsg = new LinkedHashMap<>();
                    toolMsg.put("role", "tool");
                    toolMsg.put("tool_call_id", callId);
                    toolMsg.put("content", toolResult);
                    messages.add(toolMsg);
                }
                continue;
            }

            String content = choiceMessage.path("content").asText("");
            if (StringUtils.hasText(content)) {
                finalReply = content.trim();
            }
            break;
        }

        AiChatResponse response = new AiChatResponse();
        response.setReply(finalReply);
        response.setRecommendedItems(new ArrayList<>(ctx.getItemMap().values()));
        response.setRecommendedWanted(new ArrayList<>(ctx.getWantedMap().values()));
        response.setWantedDraft(ctx.getWantedDraft());
        response.setItemDraft(ctx.getItemDraft());
        response.setUsedTools(new ArrayList<>(ctx.getUsedTools()));
        return response;
    }

    private List<Map<String, Object>> buildInitialMessages(String systemPrompt, AiChatRequest request) {
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));

        List<AiChatRequest.AiHistoryMessage> history = request.getHistory();
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - MAX_HISTORY_MESSAGES);
            for (int i = start; i < history.size(); i++) {
                AiChatRequest.AiHistoryMessage h = history.get(i);
                if (h != null && StringUtils.hasText(h.getContent())
                        && ("user".equals(h.getRole()) || "assistant".equals(h.getRole()))) {
                    messages.add(Map.of("role", h.getRole(), "content", h.getContent().trim()));
                }
            }
        }
        messages.add(Map.of("role", "user", "content", request.getMessage().trim()));
        return messages;
    }

    private RestClient buildRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int ms = Math.max(aiProperties.getTimeoutSeconds(), 10) * 1000;
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofMillis(ms));

        String baseUrl = aiProperties.getBaseUrl().endsWith("/")
                ? aiProperties.getBaseUrl().substring(0, aiProperties.getBaseUrl().length() - 1)
                : aiProperties.getBaseUrl();

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + aiProperties.getApiKey().trim())
                .build();
    }

    private JsonNode callChatCompletions(RestClient client, Map<String, Object> body) {
        try {
            String raw = client.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return objectMapper.readTree(raw);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用大模型 API 失败: {}", e.getMessage(), e);
            throw new BusinessException(502, "调用 AI 大模型服务失败，请检查 API Key、网络或模型名称配置");
        }
    }
}
