# 前端接口对接文档：商品收藏 & 留言咨询模块

> 本文档供前端开发 AI 直接读取对接，对应数据库已建好的 `biz_favorite` 与 `biz_comment` 表。

---

## 一、商品收藏接口（`/favorites`）

### 1. 查询商品收藏状态与收藏人数（游客可访问）
- **URL**：`GET /favorites/item/{itemId}`
- **鉴权**：不需要登录（已登录时返回当前用户是否已收藏 `favorited`；未登录时 `favorited` 固定为 `false`）
- **响应示例**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "favorited": true,
      "count": 12
    }
  }
  ```

### 2. 收藏 / 取消收藏切换（需登录）
- **URL**：`POST /favorites/{itemId}`
- **鉴权**：需要登录
- **说明**：未收藏则收藏，已收藏则取消收藏，直接返回切换后的最新 `{ favorited, count }`，前端可直接用返回值更新图标状态与数字。

### 3. 我的收藏商品分页（需登录）
- **URL**：`GET /favorites/my?page=1&size=10`
- **鉴权**：需要登录
- **响应**：`Result<IPage<ItemVO>>`（与首页商品列表 `GET /items` 返回的 `ItemVO` 结构完全一致，可直接复用商品卡片组件）。

---

## 二、商品留言咨询接口（`/comments`）

### 1. 查询某商品的留言列表（游客可访问）
- **URL**：`GET /comments/item/{itemId}`
- **鉴权**：不需要登录
- **说明**：后端已组装好**二级树形结构**（一级留言按最新时间倒序，楼内回复 `replies` 按时间正序），并自动带出 `isSeller` 标识（为 `true` 时前端可高亮显示“卖家”徽章）。
- **响应示例**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": [
      {
        "id": 10,
        "itemId": 1,
        "userId": 3,
        "userNickname": "李同学",
        "userAvatar": null,
        "isSeller": false,
        "parentId": 0,
        "content": "请问电池健康度还有多少，送保护壳吗？",
        "createTime": "2026-12-21 14:00:00",
        "replies": [
          {
            "id": 11,
            "itemId": 1,
            "userId": 2,
            "userNickname": "普通用户",
            "userAvatar": null,
            "isSeller": true,
            "parentId": 10,
            "content": "95% 左右，保护壳和类纸膜都一起送~",
            "createTime": "2026-12-21 14:02:00",
            "replies": null
          }
        ]
      }
    ]
  }
  ```

### 2. 发表留言或回复（需登录）
- **URL**：`POST /comments`
- **鉴权**：需要登录
- **请求体（JSON）**：
  ```json
  {
    "itemId": 1,
    "parentId": 0,
    "content": "请问今天晚上图书馆门口方便看货吗？"
  }
  ```
  - 一级留言：`parentId` 不传或传 `0`
  - 回复某条留言：`parentId` 传被回复留言的 `id`
  - `content`：必填，最多 500 字符
- **响应**：`Result<CommentVO>`（返回刚发表的留言对象，前端可直接插入列表或刷新列表）

### 3. 删除留言（需登录）
- **URL**：`DELETE /comments/{id}`
- **鉴权**：仅留言发布者本人、该商品卖家或管理员可删除（删除一级留言时会同步级联删除其楼内回复）
- **响应**：`Result<Boolean>`
