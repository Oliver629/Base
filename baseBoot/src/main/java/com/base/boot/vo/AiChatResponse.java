package com.base.boot.vo;

import com.base.boot.dto.ItemSaveRequest;
import com.base.boot.dto.WantedSaveRequest;
import lombok.Data;

import java.util.List;

/** AI 助手对话响应（含自然语言回复 + 结构化推荐卡片/发布草稿）。 */
@Data
public class AiChatResponse {

    /** AI 自然语言回复内容 */
    private String reply;

    /** 买家助手：本轮检索并推荐的在售商品列表 */
    private List<ItemVO> recommendedItems;

    /** 卖家助手：本轮匹配到的广场求购帖列表 */
    private List<WantedVO> recommendedWanted;

    /** 买家助手：当广场无合适商品时生成的求购草稿（前端可一键填入发布页） */
    private WantedSaveRequest wantedDraft;

    /** 卖家助手：智能生成的商品发布草稿（前端可一键填入发布页） */
    private ItemSaveRequest itemDraft;

    /** 本轮 AI 自主调用过的后端工具名称（用于前端展示“AI 已查询...”） */
    private List<String> usedTools;
}
