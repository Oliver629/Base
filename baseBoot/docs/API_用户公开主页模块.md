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
      "sellerReviewCount": 3,
      "sellerGoodRate": 100.0,
      "sellerAvgRating": 5.0,
      "buyerReviewCount": 1
    }
  }
  ```

### 2. 查询 TA 发布的在售二手商品（游客可访问）
- **URL**：`GET /items?sellerId={userId}&page=1&size=10`
- **鉴权**：不需要登录
- **说明**：复用已有的 `GET /items` 接口，传入 `sellerId` 即可只查该用户当前在售（`status=1`）的商品分页，结构为 `Result<IPage<ItemVO>>`。

### 3. 查询别人对 TA 卖出货品的评价（游客可访问）
- **URL**：`GET /reviews/seller/{userId}?page=1&size=10`
- **鉴权**：不需要登录
- **响应**：`Result<SellerReviewSummaryVO>`（包含 `totalCount`、`goodRate`、`avgRating` 以及 `reviews` 分页列表）。

### 4. 查询 TA 买别人东西时给出的评价（游客可访问）
- **URL**：`GET /reviews/buyer/{userId}?page=1&size=10`
- **鉴权**：不需要登录
- **响应**：`Result<IPage<ReviewVO>>`（每条评价包含购买的商品 `itemId`、`itemTitle`、`itemCover`、给出的星级 `rating`、评价内容 `content` 与时间 `createTime`，点击商品可跳转到 `/market/item/${itemId}`）。

---

## 二、前端页面与跳转配合建议

1. **新增公开路由 `/user/:id`**（挂在 `PortalLayout` 下，设置 `meta: { public: true }` 允许游客访问）：
   - **顶部个人信息卡片**：展示头像、昵称、`campusVerified`（安大邮箱认证徽章）、加入时间、在售数/已售出数、卖家好评率（`sellerGoodRate%`）与平均分（`sellerAvgRating`），以及 **【私信 TA】** 按钮（非本人时显示，点击跳转到 `/profile/notifications?tab=messages&peerId=${userId}`）。
   - **下方 3 个 Tab 切换**：
     - **Tab 1：TA 的在售闲置（`onSaleItemCount`）** → 调 `GET /items?sellerId={userId}`，复用商品卡片，点击跳 `/market/item/${item.id}`。
     - **Tab 2：收到的评价 / 卖出评价（`sellerReviewCount`）** → 调 `GET /reviews/seller/{userId}`，展示别人对 TA 卖出货品的评价。
     - **Tab 3：发出的评价 / 买到评价（`buyerReviewCount`）** → 调 `GET /reviews/buyer/{userId}`，展示 TA 买别人东西时写的评价。

2. **全局头像点击跳转入口**（以下位置点击对方头像/昵称均可跳转 `/user/${targetUserId}`）：
   - 私信聊天窗口顶部对方头像 & 会话列表头像（`peerUserId`）
   - 商品详情页卖家信息卡片（`detail.sellerId`）
   - 商品留言区用户头像（`comment.userId`）
