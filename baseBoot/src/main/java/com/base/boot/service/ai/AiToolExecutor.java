package com.base.boot.service.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.dto.ItemQuery;
import com.base.boot.dto.ItemSaveRequest;
import com.base.boot.dto.WantedQuery;
import com.base.boot.dto.WantedSaveRequest;
import com.base.boot.entity.Category;
import com.base.boot.entity.Item;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.service.CategoryService;
import com.base.boot.service.ItemService;
import com.base.boot.service.UserService;
import com.base.boot.service.WantedService;
import com.base.boot.vo.ItemVO;
import com.base.boot.vo.UserPublicVO;
import com.base.boot.vo.WantedVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AI Agent 工具箱：把现有平台 Service 包装成 OpenAI Function Calling 工具，
 * 供「买家助手」与「卖家助手」按需查询真实数据库并生成发布草稿。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiToolExecutor {

    private final ItemService itemService;
    private final ItemMapper itemMapper;
    private final WantedService wantedService;
    private final UserService userService;
    private final CategoryService categoryService;
    private final ObjectMapper objectMapper;

    /** 单轮对话上下文，收集 AI 查到的推荐卡片与草稿供前端直接渲染。 */
    @Data
    public static class TurnContext {
        private final Map<Long, ItemVO> itemMap = new LinkedHashMap<>();
        private final Map<Long, WantedVO> wantedMap = new LinkedHashMap<>();
        private WantedSaveRequest wantedDraft;
        private ItemSaveRequest itemDraft;
        private final Set<String> usedTools = new LinkedHashSet<>();
    }

    public List<Map<String, Object>> buyerTools() {
        return List.of(
                tool("list_categories", "获取平台当前启用的商品/求购分类列表（id 与名称）", Map.of(), List.of()),
                tool("search_items", "在二手闲置广场搜索在售商品，支持关键词、分类 id、最高价和排序",
                        Map.of(
                                "keyword", prop("string", "搜索关键词，如 耳机、高数、iPad"),
                                "categoryId", prop("integer", "分类 id（可选）"),
                                "maxPrice", prop("number", "最高预算价格（可选）"),
                                "sortBy", prop("string", "排序：latest / price_asc / price_desc / views")
                        ), List.of()),
                tool("get_seller_credit", "根据卖家 userId 查询卖家公开信用（好评率、平均星级、校园认证、已售出数）",
                        Map.of("sellerId", prop("integer", "卖家用户 id")), List.of("sellerId")),
                tool("build_wanted_draft", "当广场没有合适商品或买家想发求购时，生成标准求购帖草稿供前端一键填入",
                        Map.of(
                                "categoryId", prop("integer", "分类 id（请先参考 list_categories）"),
                                "title", prop("string", "求购标题，简明扼要，不超过120字"),
                                "description", prop("string", "详细成色/配置要求描述"),
                                "expectedPrice", prop("number", "心理预期价（可选，不填表示价格私聊）"),
                                "location", prop("string", "期望校内交接地点（可选）")
                        ), List.of("categoryId", "title"))
        );
    }

    public List<Map<String, Object>> sellerTools() {
        return List.of(
                tool("list_categories", "获取平台当前启用的商品分类列表（id 与名称）", Map.of(), List.of()),
                tool("query_market_prices", "查询平台内同类在售与已售商品的真实价格行情（最低/最高/均价及参考样本）",
                        Map.of(
                                "keyword", prop("string", "商品关键词，如 罗技鼠标、高数、iPad"),
                                "categoryId", prop("integer", "分类 id（可选）")
                        ), List.of()),
                tool("search_matching_wanted", "查询求购广场中正在求购同类物品的帖子，帮助卖家找到潜在买家",
                        Map.of(
                                "keyword", prop("string", "求购关键词"),
                                "categoryId", prop("integer", "分类 id（可选）")
                        ), List.of()),
                tool("build_item_draft", "根据卖家描述与行情，生成规范的闲置商品发布草稿供前端一键填入",
                        Map.of(
                                "categoryId", prop("integer", "分类 id（请先参考 list_categories）"),
                                "title", prop("string", "吸引人的商品标题，不超过120字"),
                                "description", prop("string", "结构化的商品成色、配件、交易方式描述"),
                                "price", prop("number", "建议售价（大于0）"),
                                "originalPrice", prop("number", "参考原价（可选）"),
                                "conditionLevel", prop("string", "成色等级，如 全新、99新、95新、9成新、8成新"),
                                "location", prop("string", "建议校内交易地点（可选）")
                        ), List.of("categoryId", "title", "price"))
        );
    }

    public String execute(String toolName, String argumentsJson, TurnContext ctx) {
        ctx.getUsedTools().add(toolName);
        try {
            JsonNode args = StringUtils.hasText(argumentsJson)
                    ? objectMapper.readTree(argumentsJson)
                    : objectMapper.createObjectNode();

            return switch (toolName) {
                case "list_categories" -> toJson(listCategories());
                case "search_items" -> toJson(searchItems(args, ctx));
                case "get_seller_credit" -> toJson(getSellerCredit(args));
                case "build_wanted_draft" -> buildWantedDraft(args, ctx);
                case "query_market_prices" -> toJson(queryMarketPrices(args));
                case "search_matching_wanted" -> toJson(searchMatchingWanted(args, ctx));
                case "build_item_draft" -> buildItemDraft(args, ctx);
                default -> "{\"error\":\"未知工具: " + toolName + "\"}";
            };
        } catch (Exception e) {
            log.warn("AI 工具执行失败 tool={}, args={}", toolName, argumentsJson, e);
            return "{\"error\":\"" + safeMsg(e.getMessage()) + "\"}";
        }
    }

    private List<Map<String, Object>> listCategories() {
        return categoryService.listEnabled().stream()
                .map(c -> Map.<String, Object>of("id", c.getId(), "name", c.getName()))
                .toList();
    }

    private List<Map<String, Object>> searchItems(JsonNode args, TurnContext ctx) {
        ItemQuery query = new ItemQuery();
        query.setKeyword(text(args, "keyword"));
        query.setCategoryId(longVal(args, "categoryId"));
        query.setMaxPrice(decimalVal(args, "maxPrice"));
        query.setSortBy(text(args, "sortBy"));

        IPage<ItemVO> page = itemService.pagePublicItems(query, new Page<>(1, 6));
        List<ItemVO> records = page.getRecords() != null ? page.getRecords() : Collections.emptyList();
        List<Map<String, Object>> summary = new ArrayList<>();
        for (ItemVO item : records) {
            ctx.getItemMap().put(item.getId(), item);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("title", item.getTitle());
            row.put("price", item.getPrice());
            row.put("conditionLevel", item.getConditionLevel());
            row.put("location", item.getLocation());
            row.put("categoryName", item.getCategoryName());
            row.put("sellerId", item.getSellerId());
            row.put("sellerNickname", item.getSellerNickname());
            summary.add(row);
        }
        return summary;
    }

    private Map<String, Object> getSellerCredit(JsonNode args) {
        Long sellerId = longVal(args, "sellerId");
        if (sellerId == null) {
            return Map.of("error", "缺少 sellerId");
        }
        UserPublicVO profile = userService.getPublicProfile(sellerId);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("sellerId", profile.getId());
        res.put("nickname", profile.getNickname());
        res.put("campusVerified", profile.getCampusVerified());
        res.put("onSaleItemCount", profile.getOnSaleItemCount());
        res.put("soldItemCount", profile.getSoldItemCount());
        res.put("sellerReviewCount", profile.getSellerReviewCount());
        res.put("sellerGoodRate", profile.getSellerGoodRate());
        res.put("sellerAvgRating", profile.getSellerAvgRating());
        return res;
    }

    private String buildWantedDraft(JsonNode args, TurnContext ctx) {
        WantedSaveRequest draft = new WantedSaveRequest();
        draft.setCategoryId(resolveCategoryId(longVal(args, "categoryId")));
        draft.setTitle(text(args, "title"));
        draft.setDescription(text(args, "description"));
        draft.setExpectedPrice(decimalVal(args, "expectedPrice"));
        draft.setLocation(text(args, "location"));
        ctx.setWantedDraft(draft);
        return "{\"status\":\"ok\",\"message\":\"已生成求购草稿，请引导用户在前端确认后发布\"}";
    }

    private Map<String, Object> queryMarketPrices(JsonNode args) {
        String keyword = text(args, "keyword");
        Long categoryId = longVal(args, "categoryId");

        LambdaQueryWrapper<Item> wrapper = Wrappers.<Item>lambdaQuery()
                .in(Item::getStatus, 1, 3)
                .eq(categoryId != null, Item::getCategoryId, categoryId)
                .orderByDesc(Item::getId)
                .last("LIMIT 20");
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Item::getTitle, keyword).or().like(Item::getDescription, keyword));
        }

        List<Item> samples = itemMapper.selectList(wrapper);
        if (samples.isEmpty()) {
            return Map.of("sampleCount", 0, "message", "暂无同类商品历史样本，请结合商品原价与成色自行给出合理建议");
        }
        BigDecimal min = samples.stream().map(Item::getPrice).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal max = samples.stream().map(Item::getPrice).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal sum = samples.stream().map(Item::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avg = sum.divide(BigDecimal.valueOf(samples.size()), 2, RoundingMode.HALF_UP);

        List<Map<String, Object>> refs = samples.stream().limit(5).map(i -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", i.getTitle());
            m.put("price", i.getPrice());
            m.put("conditionLevel", i.getConditionLevel());
            m.put("status", Integer.valueOf(3).equals(i.getStatus()) ? "已售出" : "在售中");
            return m;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("sampleCount", samples.size());
        res.put("minPrice", min);
        res.put("maxPrice", max);
        res.put("avgPrice", avg);
        res.put("references", refs);
        return res;
    }

    private List<Map<String, Object>> searchMatchingWanted(JsonNode args, TurnContext ctx) {
        WantedQuery query = new WantedQuery();
        query.setKeyword(text(args, "keyword"));
        query.setCategoryId(longVal(args, "categoryId"));
        IPage<WantedVO> page = wantedService.pagePublic(query, new Page<>(1, 6));
        List<WantedVO> records = page.getRecords() != null ? page.getRecords() : Collections.emptyList();
        List<Map<String, Object>> summary = new ArrayList<>();
        for (WantedVO w : records) {
            ctx.getWantedMap().put(w.getId(), w);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", w.getId());
            row.put("title", w.getTitle());
            row.put("expectedPrice", w.getExpectedPrice());
            row.put("location", w.getLocation());
            row.put("buyerNickname", w.getBuyerNickname());
            row.put("offerCount", w.getOfferCount());
            summary.add(row);
        }
        return summary;
    }

    private String buildItemDraft(JsonNode args, TurnContext ctx) {
        ItemSaveRequest draft = new ItemSaveRequest();
        draft.setCategoryId(resolveCategoryId(longVal(args, "categoryId")));
        draft.setTitle(text(args, "title"));
        draft.setDescription(text(args, "description"));
        draft.setPrice(decimalVal(args, "price"));
        draft.setOriginalPrice(decimalVal(args, "originalPrice"));
        String cond = text(args, "conditionLevel");
        draft.setConditionLevel(StringUtils.hasText(cond) ? cond : "9成新");
        draft.setLocation(text(args, "location"));
        draft.setStock(1);
        ctx.setItemDraft(draft);
        return "{\"status\":\"ok\",\"message\":\"已生成商品发布草稿，请提示用户补充实物照片后确认发布\"}";
    }

    private Long resolveCategoryId(Long categoryId) {
        List<Category> enabled = categoryService.listEnabled();
        if (categoryId != null && enabled.stream().anyMatch(c -> c.getId().equals(categoryId))) {
            return categoryId;
        }
        return enabled.isEmpty() ? 1L : enabled.get(0).getId();
    }

    private Map<String, Object> tool(String name, String description, Map<String, Object> properties, List<String> required) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        params.put("properties", properties);
        if (!required.isEmpty()) {
            params.put("required", required);
        }
        return Map.of(
                "type", "function",
                "function", Map.of(
                        "name", name,
                        "description", description,
                        "parameters", params
                )
        );
    }

    private Map<String, Object> prop(String type, String description) {
        return Map.of("type", type, "description", description);
    }

    private String text(JsonNode node, String field) {
        JsonNode child = node.get(field);
        return (child == null || child.isNull() || !StringUtils.hasText(child.asText())) ? null : child.asText().trim();
    }

    private Long longVal(JsonNode node, String field) {
        JsonNode child = node.get(field);
        return (child == null || child.isNull() || !child.isNumber()) ? null : child.asLong();
    }

    private BigDecimal decimalVal(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return null;
        }
        try {
            return new BigDecimal(child.asText().trim());
        } catch (Exception e) {
            return null;
        }
    }

    private String toJson(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    private String safeMsg(String msg) {
        return msg == null ? "执行失败" : msg.replace("\"", "'");
    }
}
