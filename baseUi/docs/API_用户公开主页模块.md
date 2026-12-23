# 前端接口对接文档：用户公开主页（TA的主页）

> 本文档供前端开发 AI 直接读取对接：用于实现从私聊界面、商品详情、留言区等任意位置点击用户头像进入「TA的主页」，查看 TA 卖的二手货品、别人对 TA 卖出货品的评价、以及 TA 买别人东西时给出的评价。

---

## 一、后端接口清单

### 1. 查询用户公开资料与信用统计（游客可访问）
- **URL**：`GET /users/{userId}/public`
- **鉴权**：不需要登录
- **响应示例（`UserPublicVO`，已脱敏不含密码/手机号/邮箱）**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "id": 2,
      "nickname": "张同学",
      "avatar": "/uploads/avatar.jpg",
      "campusVerified": true,
      "createTime": "2026-12-21 16:00:00",
      "onSaleItemCount": 2,
      "soldItemCount": 1,
      "wantedCount": 1,
      "sellerReviewCount": 3,
      "sellerGoodRate": 100.0,
      "sellerAvgRating": 5.0,
      "buyerReceivedReviewCount": 2,
      "buyerGoodRate": 100.0,
      "buyerAvgRating": 5.0,
      "buyerReviewCount": 1
    }
  }
  ```

### 2. 查询 TA 发布的在售二手商品（支持主页内搜索，游客可访问）
- **URL**：`GET /items?sellerId={userId}&keyword={keyword}&categoryId={categoryId}&sortBy={sortBy}&page=1&size=10`
- **鉴权**：不需要登录
- **说明**：复用已有的 `GET /items` 接口，传入 `sellerId` 即可只查该用户当前在售（`status=1`）的商品分页，同时支持传入 `keyword`（关键词模糊匹配标题/描述）、`categoryId`、`sortBy`（`latest` / `price_asc` / `price_desc` / `views`）实现**在 TA 的主页内搜索 TA 卖的商品**，结构为 `Result<IPage<ItemVO>>`。

### 3. 查询 TA 发布的求购帖（游客可访问）
- **URL**：`GET /wanted?buyerId={userId}&keyword={keyword}&page=1&size=10`
- **鉴权**：不需要登录
- **说明**：复用求购广场 `GET /wanted` 接口，传入 `buyerId={userId}` 即可查询该用户当前求购中（默认 `status=1`）的求购帖列表，也支持 `keyword` 关键词搜索，结构为 `Result<IPage<WantedVO>>`，点击求购卡片跳转到 `/wanted/${wanted.id}`。

### 4. 查询别人对 TA 卖出货品的评价（TA 作为卖家收到的评价，游客可访问）
- **URL**：`GET /reviews/seller/{userId}?page=1&size=10`
- **鉴权**：不需要登录
- **响应**：`Result<SellerReviewSummaryVO>`（包含 `totalCount`、`goodRate`、`avgRating` 以及 `reviews` 分页列表）。

### 5. 查询别人对 TA 作为买家的评价（TA 作为买家收到的卖家评价，游客可访问）
- **URL**：`GET /reviews/buyer-received/{userId}?page=1&size=10`
- **鉴权**：不需要登录
- **响应**：`Result<SellerReviewSummaryVO>`（包含 `totalCount`、`goodRate`、`avgRating` 以及 `reviews` 分页列表）。

### 6. 查询 TA 买别人东西时给出的评价（游客可访问）
- **URL**：`GET /reviews/buyer/{userId}?page=1&size=10`
- **鉴权**：不需要登录
- **响应**：`Result<IPage<ReviewVO>>`（每条评价包含购买的商品 `itemId`、`itemTitle`、`itemCover`、给出的星级 `rating`、评价内容 `content` 与时间 `createTime`，点击商品可跳转到 `/market/item/${itemId}`）。

---

## 二、前端页面与跳转配合建议

1. **新增公开路由 `/user/:id`**（挂在 `PortalLayout` 下，设置 `meta: { public: true }` 允许游客访问）：
   - **顶部个人信息卡片**：展示头像、昵称、`campusVerified`（安大邮箱认证徽章）、加入时间、在售数/已售出数、卖家好评率（`sellerGoodRate%`）与平均分（`sellerAvgRating`）：
     - **访问他人主页时**（`currentUser?.id !== Number(route.params.id)`）：显示 **【私信 TA】** 按钮，点击跳转到 `/profile/notifications?tab=messages&peerId=${userId}`；
     - **本人预览自己主页时**（`currentUser?.id === Number(route.params.id)`）：隐藏【私信 TA】按钮，可展示轻量提示（“当前正在以他人视角预览你的公开主页”）及 **【返回编辑资料】** 快捷按钮跳转个人中心。
   - **下方 4 个 Tab 切换**：
     - **Tab 1：TA 的在售闲置（`onSaleItemCount`）** → 在 Tab 顶部提供搜索框（`keyword`）与排序筛选，调 `GET /items?sellerId={userId}&keyword=...`，复用商品卡片，点击跳 `/market/item/${item.id}`。
     - **Tab 2：TA 的求购（`wantedCount`）** → 调 `GET /wanted?buyerId={userId}`（也可带搜索框 `keyword`），展示该用户求购中的帖子卡片（标题、心理预期价、地点、报价数），点击跳 `/wanted/${wanted.id}`。
     - **Tab 3：卖家信用评价（`sellerReviewCount`）** → 调 `GET /reviews/seller/{userId}`，展示别人对 TA 卖出货品的评价。
     - **Tab 4：买家信用评价（`buyerReceivedReviewCount`）** → 调 `GET /reviews/buyer-received/{userId}`，展示卖家对 TA 作为买家时的评价。
     - **Tab 5：TA 发出的评价（`buyerReviewCount`）** → 调 `GET /reviews/buyer/{userId}`，展示 TA 买别人东西时写的评价。

2. **全局头像点击跳转入口**（以下位置点击任意用户头像/昵称——包括点击自己发布的帖子头像——均可跳转 `/user/${targetUserId}`）：
   - 私信聊天窗口顶部对方头像 & 会话列表头像（`peerUserId`）
   - 商品详情页卖家信息卡片（`detail.sellerId`）
   - 求购广场 / 求购详情页求购人与报价卖家头像（`buyerId` / `sellerId`）
   - 商品留言区用户头像（`comment.userId`）

3. **个人中心「预览我的公开主页」专属入口**：
   - 在个人中心顶部资料卡片旁（或右上角用户头像下拉菜单中）新增 **【查看我的公开主页】**（或 **【他人视角预览】**）按钮，点击直接跳转 `/user/${currentUser.id}`，方便用户以第三方视角查看自己对外展示的在售闲置、求购帖、信用评分与评价。
