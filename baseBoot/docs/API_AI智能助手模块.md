# AI 智能交易助手模块（买家助手 + 卖家助手）前端对接文档

> 本文档对应后端 `AiController`（路由前缀 `/ai`），基于大模型 Function Calling 能力连接平台真实数据库，提供 **AI 买家找货助手** 与 **AI 卖家发帖估价助手**。

---

## 一、接口列表

### 1. AI 买家助手对话（公开/登录均可）

- **URL**：`POST /ai/buyer/chat`
- **鉴权**：不需要登录（游客与登录用户均可使用）
- **能力**：根据自然语言搜索在售商品、核查卖家信用、广场无货时生成求购草稿。
- **请求体（JSON，`AiChatRequest`）**：

```json
{
  "message": "帮我找一个 500 块以下、成色好点的降噪耳机，顺便看看卖家靠谱吗",
  "history": [
    { "role": "user", "content": "你好" },
    { "role": "assistant", "content": "你好！我是校园二手买家助手，请告诉我你想找什么物品、预算和交接地点~" }
  ]
}
```

- `message`：必填，最多 1000 字符。
- `history`：可选，历史对话数组（建议前端保留最近 6~10 条，`role` 为 `"user"` 或 `"assistant"`）。

---

### 2. AI 卖家助手对话（公开/登录均可）

- **URL**：`POST /ai/seller/chat`
- **鉴权**：不需要登录
- **能力**：查询平台同类商品历史行情（最低/最高/均价）、匹配广场上正在求购的同学、生成规范的商品发布草稿。
- **请求体（JSON）**：同 `POST /ai/buyer/chat`。

---

## 二、统一响应结构 `Result<AiChatResponse>`

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "reply": "帮你找到 1 款符合预算的降噪耳机……",
    "recommendedItems": [
      {
        "id": 12,
        "title": "索尼 WF-1000XM4 蓝牙降噪耳机",
        "price": 450.00,
        "conditionLevel": "9成新",
        "location": "东区图书馆",
        "sellerId": 2,
        "sellerNickname": "张同学"
      }
    ],
    "recommendedWanted": [
      {
        "id": 2,
        "title": "求购一台成色较好的蓝牙降噪耳机",
        "expectedPrice": 750.00,
        "location": "东区图书馆一楼",
        "offerCount": 1
      }
    ],
    "wantedDraft": {
      "categoryId": 1,
      "title": "求购 500 元以内降噪耳机",
      "description": "图书馆自习用，要求续航正常、无明显划痕",
      "expectedPrice": 450.00,
      "location": "东区图书馆"
    },
    "itemDraft": null,
    "usedTools": ["list_categories", "search_items", "get_seller_credit"]
  }
}
```

### 字段说明

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `reply` | `String` | AI 生成的自然语言回复（支持换行分点展示） |
| `recommendedItems` | `List<ItemVO>` | 买家助手查到的真实在售商品列表（无则为空数组 `[]`） |
| `recommendedWanted` | `List<WantedVO>` | 卖家助手匹配到的求购帖列表（无则为空数组 `[]`） |
| `wantedDraft` | `WantedSaveRequest \| null` | 买家助手生成的求购草稿（非空时展示「一键去发布求购」按钮） |
| `itemDraft` | `ItemSaveRequest \| null` | 卖家助手生成的商品发布草稿（非空时展示「一键去发布商品」按钮） |
| `usedTools` | `List<String>` | 本轮 AI 调用过的工具名，可用于气泡顶部展示「已查询：在售商品、卖家信用」 |

> 若后端尚未配置大模型 `API_KEY`，接口会返回 `code: 503` 及提示信息；若调用大模型超时或密钥无效，返回 `code: 502`，前端直接弹窗提示 `message` 即可。

---

## 三、前端 UI 与跳转建议

1. **悬浮 AI 助手入口**：
   - 在 `PortalLayout` 右下角增加悬浮按钮（如「AI 交易助手」），点击打开侧边抽屉/弹窗；
   - 顶部提供两个模式切换 Tab：**「买家找货助手」**（调 `/ai/buyer/chat`）和 **「卖家发帖助手」**（调 `/ai/seller/chat`）。
2. **卡片与草稿联动**：
   - 当 `recommendedItems.length > 0`：在 AI 回复气泡下方渲染精简商品卡片（封面、标题、价格、地点），点击跳转 `/market/item/${item.id}`。
   - 当 `recommendedWanted.length > 0`：渲染求购卡片（标题、心理预期价、地点），点击跳转 `/wanted/${wanted.id}` 去报价。
   - 当 `wantedDraft != null`：显示 **【一键填入求购表单】** 按钮，点击后跳转到发布求购页面并自动填充表单（用户确认后再点提交）。
   - 当 `itemDraft != null`：显示 **【一键填入发布商品】** 按钮，点击后跳转到发布闲置页面并自动填充标题、描述、价格、成色、分类、地点（提醒用户补传图片后发布）。
