# 前端接口对接文档：交易评价 & 站内消息通知模块

> 本文档供前端开发 AI 直接读取对接，涵盖：买家收货后评价、卖家信用好评率展示、顶部小铃铛站内消息提醒。

---

## 一、交易评价与双向信用接口（`/reviews`）

> 支持**买卖双方双向互评**：订单确认收货完成（`status === 4`）后，买家可评价卖家（`reviewerRole=1`），卖家也可评价买家（`reviewerRole=2`），双方各自最多评价一次。

### 1. 提交订单评价（需登录，已完成订单的买家或卖家本人）
- **URL**：`POST /reviews`
- **鉴权**：需要登录
- **前提条件**：订单 `status === 4`（已确认收货完成），且当前登录方尚未对该订单评价过（后端会自动识别当前用户是买家还是卖家）。
- **请求体（JSON）**：
  ```json
  {
    "orderNo": "ORD202612201000001001",
    "rating": 5,
    "content": "东西成色很新，校友当面交接很靠谱！"
  }
  ```
  - 必填：`orderNo`、`rating`（整数 `1~5`）、`content`（最多 500 字符）
- **响应**：`Result<ReviewVO>`

### 2. 查询某笔订单的双向评价（需登录）
- **URL**：`GET /reviews/order/{orderNo}`
- **鉴权**：需要登录（买家、卖家或管理员）
- **说明**：用于「我的订单」「我卖出的订单」页面判断是否已互评及查看双方评价。返回 `OrderReviewPairVO`：
  ```json
  {
    "orderNo": "ORD202612201000001001",
    "buyerReview": { "...买家评卖家 ReviewVO，未评为 null..." },
    "sellerReview": { "...卖家评买家 ReviewVO，未评为 null..." }
  }
  ```

### 3. 查询用户作为卖家收到的信用汇总与历史评价（游客可访问）
- **URL**：`GET /reviews/seller/{sellerId}?page=1&size=10`
- **鉴权**：不需要登录
- **用途**：在**商品详情页（卖家信息卡片）**与**TA 的公开主页**展示卖家平均星级、好评率与历史评价列表（`reviewerRole = 1`）。
- **响应示例（`SellerReviewSummaryVO`）**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "sellerId": 4,
      "sellerNickname": "王同学",
      "sellerAvatar": null,
      "totalCount": 1,
      "goodCount": 1,
      "goodRate": 100.0,
      "avgRating": 5.0,
      "reviews": {
        "records": [
          {
            "id": 1,
            "orderNo": "ORD202612201000001001",
            "itemId": 6,
            "itemTitle": "罗技 MX Master 3S 无线办公鼠标（静谧黑）",
            "itemCover": null,
            "reviewerId": 2,
            "reviewerNickname": "张同学",
            "reviewerAvatar": null,
            "targetUserId": 4,
            "targetUserNickname": "王同学",
            "targetUserAvatar": null,
            "reviewerRole": 1,
            "rating": 5,
            "content": "鼠标几乎全新，同学人很爽快，当面验货一切正常！",
            "createTime": "2026-12-21 16:30:00"
          }
        ],
        "total": 1,
        "size": 10,
        "current": 1,
        "pages": 1
      }
    }
  }
  ```

### 4. 查询用户作为买家收到的卖家评价汇总与分页（游客可访问）
- **URL**：`GET /reviews/buyer-received/{buyerId}?page=1&size=10`
- **鉴权**：不需要登录
- **用途**：在**TA 的公开主页**展示别人作为卖家对 TA 的评价与买家信用分（`reviewerRole = 2`，响应结构同 `SellerReviewSummaryVO`）。

---

## 二、站内消息通知接口（`/notifications`，全部需登录）

> 后端已在 **商品留言/回复、买家付款成功、卖家确认交付、买家确认收货、订单取消、收到评价** 时自动给对方发送站内消息。

### 1. 查询未读消息数（右上角铃铛红点）
- **URL**：`GET /notifications/unread-count`
- **鉴权**：需要登录
- **响应**：`Result<Long>`（例如 `{ code: 200, data: 3 }`）
- **前端建议**：在顶部导航栏（`PortalLayout` / 个人中心）登录状态下进入页面或每隔 30 秒拉取一次；`data > 0` 时在小铃铛图标上显示小红点数字。

### 2. 分页查询我的站内消息
- **URL**：`GET /notifications?page=1&size=10&isRead=0`
- **Query 参数**：`page`（默认 1）、`size`（默认 10）、`isRead`（选填：`0=未读`，`1=已读`，不传查全部）
- **响应 `records` 单条结构（`Notification`）**：
  ```json
  {
    "id": 1,
    "userId": 2,
    "type": "COMMENT",
    "title": "收到新的商品留言回复",
    "content": "李同学回复了你在「iPad Air 5 64G 深空灰」下的提问",
    "bizId": "1",
    "isRead": 0,
    "createTime": "2026-12-21 16:30:00"
  }
  ```
- **前端点击消息跳转规则**：
  - `type === "COMMENT"` 且 `bizId` 非空 → 调一次标为已读后，跳转到商品详情页 `/market/item/${bizId}`
  - `type === "ORDER"` 且 `bizId` 非空 → 调一次标为已读后，跳转到我的订单页 `/profile/orders`（可附带 `?orderNo=${bizId}`）

### 3. 标记单条消息为已读
- **URL**：`PUT /notifications/{id}/read`
- **响应**：`Result<Boolean>`

### 4. 一键全部标为已读
- **URL**：`PUT /notifications/read-all`
- **响应**：`Result<Boolean>`

---

## 三、用户私信接口（`/messages`，全部需登录）

> **核心防骚扰规则**：任何登录用户都可以给其他用户发送私信，但**在对方回复过你之前，你最多只能向对方发送 1 条私信**（对方只要回复 1 条，双方即可自由畅聊）。接口会直接返回 `canSend`（Boolean）和 `sendTip`（提示文案），前端可直接据此禁用发送按钮并提示。

### 1. 发送私信
- **URL**：`POST /messages`
- **请求体（JSON）**：
  ```json
  {
    "receiverId": 2,
    "itemId": 1,
    "content": "同学你好，请问这个 iPad 还在吗？"
  }
  ```
  - 必填：`receiverId`（接收方用户 id，不能是自己）、`content`（最多 500 字符）
  - 选填：`itemId`（从商品详情页点“私信卖家”时建议传入，会话里会带出关联商品标题）
- **响应**：`Result<PrivateMessageVO>`
- **限制提示**：若对方尚未回复且你已发过 1 条，后端会返回 `code=400, message="对方回复前只能发送一条私信，请耐心等待对方回复"`。

### 2. 查询我的私信会话列表
- **URL**：`GET /messages/conversations`
- **响应示例（`List<ConversationVO>`）**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": [
      {
        "peerUserId": 3,
        "peerNickname": "李同学",
        "peerAvatar": null,
        "lastContent": "你好，2600 诚心要的话今晚图书馆门口可以直接带走。",
        "lastTime": "2026-12-22 11:30:00",
        "unreadCount": 1,
        "canSend": true
      }
    ]
  }
  ```

### 3. 查看与指定用户的私信聊天记录（自动标为已读）
- **URL**：`GET /messages/with/{peerUserId}`
- **说明**：打开会话时调用，后端会自动把对方发给你的未读私信全部标为已读。
- **响应示例（`PrivateChatVO`）**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "peerUserId": 2,
      "peerNickname": "张同学",
      "peerAvatar": null,
      "canSend": false,
      "sendTip": "对方回复前只能发送一条私信，请耐心等待对方回复",
      "messages": [
        {
          "id": 3,
          "senderId": 4,
          "senderNickname": "王同学",
          "senderAvatar": null,
          "receiverId": 2,
          "itemId": 2,
          "itemTitle": "计算机考研 408 全套教材+历年真题（几乎全新）",
          "itemCover": "/uploads/book.jpg",
          "itemPrice": 68.00,
          "content": "你好，408 全套教材还在吗？我想全收。",
          "isRead": 0,
          "isMine": true,
          "createTime": "2026-12-22 11:35:00"
        }
      ]
    }
  }
  ```

### 4. 查询未读私信总条数
- **URL**：`GET /messages/unread-count`
- **响应**：`Result<Long>`

---

## 四、前端需要配合改造的页面清单

1. **我的订单页（`views/order/my.vue`）**：
   - 在“我买到的”Tab 下，对 `status === 4`（已完成）的订单调 `GET /reviews/order/{orderNo}`；若返回 `data === null`，显示 **【去评价】** 按钮（弹窗选 1~5 星 + 填评价内容提交 `POST /reviews`）；若已评价，展示“已评价 X 星”。
2. **商品详情页（`views/item/detail.vue`）**：
   - 卖家信息卡片增加 **好评率 `goodRate%`、平均分 `avgRating` 和评价条数 `totalCount`**（`GET /reviews/seller/{item.sellerId}`），以及 **【私信卖家】** 按钮（点击可跳转 `/profile/notifications?tab=messages&peerId=${item.sellerId}&itemId=${item.id}` 或直接弹窗发私信 `POST /messages`）。
3. **消息通知中心（点击头像 / 顶部铃铛进入，包含两条独立功能）**：
   - 顶部铃铛红点总数 = `GET /notifications/unread-count` + `GET /messages/unread-count` 之和。
   - 消息通知页面内拆分为 **两个 Tab**：
     - **Tab 1：留言与交易通知**（接 `/notifications`：显示商品留言回复与订单动态，支持筛选未读、点击跳转商品/订单、全部已读）。
     - **Tab 2：私信聊天**（接 `/messages`：左侧会话列表 `GET /messages/conversations` + 右侧聊天记录 `GET /messages/with/{peerUserId}`；当 `canSend === false` 时禁用输入框并展示 `sendTip`：“对方回复前只能发送一条私信，请耐心等待对方回复”）。
     - **商品卡片展示规则（仅从商品页进入时临时展示）**：
       1. **仅当从商品详情页点【私信卖家】进入聊天**（路由带有 `?itemId=xxx`）时，聊天窗口顶部才展示“当前浏览商品”卡片（可点击跳回 `/market/item/${itemId}`）；
       2. **从头像/消息通知/会话列表进入聊天**（路由不带 `itemId`）或**渲染历史聊天记录 `messages` 时**，**一律不渲染商品卡片**，只显示纯聊天气泡（`POST /messages` 也不必传 `itemId`）。
