# 前端接口对接文档：商品分类 & 二手闲置商品模块

> 本文档供前端开发与联调使用，所有接口字段、路径与校验规则均与当前后端代码 100% 对齐。

---

## 一、全局统一约定

1. **后端基础地址**：`http://localhost:8080`
2. **统一响应结构**（仅 `code === 200` 为成功）：
   ```json
   {
     "code": 200,
     "message": "success",
     "data": {},
     "timestamp": "2026-12-18 15:00:00"
   }
   ```
   - `401`：未登录或 Token 过期（前端应清除本地 Token 并跳转登录页）
   - `403`：无权限操作（如普通用户调管理员接口、修改他人商品）
   - `400` / `404` / `500`：业务提示或校验失败，直接展示 `message`
3. **鉴权方式**：
   - 登录接口 `POST /auth/login` 返回 `{ token, tokenType: "Bearer", expiresIn }`
   - 需要登录的接口请在请求头携带：`Authorization: Bearer <token>`
4. **分页入参 & 出参格式**（MyBatis-Plus `IPage`）：
   - 请求 Query 参数：`page`（默认 `1`）、`size`（默认 `10`）
   - 响应 `data` 结构：
     ```json
     {
       "records": [],
       "total": 3,
       "size": 10,
       "current": 1,
       "pages": 1
     }
     ```
5. **图片上传与回显**：
   - 上传接口：`POST /files/upload`（`multipart/form-data`，字段名 `file`，需登录）
   - 返回示例：`{ "code": 200, "data": "/uploads/abc123.jpg" }`
   - 前端展示图片时，若走 Vite/Webpack 代理需代理 `/uploads`，或直接拼接后端地址 `http://localhost:8080/uploads/abc123.jpg`。

---

## 二、商品状态字典

### `status`（商品状态）
| 值 | 含义 | 是否公开展示 |
|---|---|---|
| `0` | 已下架 | 否（仅卖家本人“我的发布”和管理员可见） |
| `1` | 上架中（在售） | **是** |
| `2` | 交易中 | 否 |
| `3` | 已售出 | 否 |

---

## 三、商品分类接口（`/categories`）

### 1. 查询启用中的分类列表（游客可访问）
- **URL**：`GET /categories`
- **鉴权**：不需要登录
- **响应示例**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": [
      {
        "id": 1,
        "name": "数码电子",
        "icon": "Monitor",
        "sort": 1,
        "status": 1,
        "createTime": "2026-12-18 15:00:00",
        "updateTime": "2026-12-18 15:00:00"
      }
    ]
  }
  ```

### 2. 查询全部分类（含停用，仅管理员）
- **URL**：`GET /categories/all`
- **鉴权**：需要登录 + `ADMIN` 角色

### 3. 新增 / 修改 / 删除分类（仅管理员）
- `POST /categories`：`{ "name": "乐器影音", "icon": "Headset", "sort": 7, "status": 1 }`
- `PUT /categories/{id}`：请求体同上
- `DELETE /categories/{id}`：若该分类下仍有商品，返回 `code=400`

---

## 四、二手闲置商品接口（`/items`）

### 1. 公开分页查询在售商品（游客可访问）
- **URL**：`GET /items`
- **鉴权**：不需要登录
- **Query 参数**（均选填）：
  | 参数名 | 类型 | 说明 |
  |---|---|---|
  | `page` | Integer | 页码，默认 `1` |
  | `size` | Integer | 每页条数，默认 `10` |
  | `keyword` | String | 关键词（模糊搜标题和描述） |
  | `categoryId` | Long | 分类 id |
  | `minPrice` | Number | 最低价 |
  | `maxPrice` | Number | 最高价 |
  | `sortBy` | String | 排序：`latest`（默认最新）、`price_asc`、`price_desc`、`views`（热度最高） |
- **响应 `records` 单条数据结构（`ItemVO`）**：
  ```json
  {
    "id": 1,
    "sellerId": 2,
    "sellerNickname": "普通用户",
    "sellerAvatar": null,
    "categoryId": 1,
    "categoryName": "数码电子",
    "title": "iPad Air 5 64G 深空灰（带原装笔）",
    "description": "大二自用学习记笔记用...",
    "coverImage": "/uploads/xxx.jpg",
    "images": ["/uploads/xxx.jpg", "/uploads/yyy.jpg"],
    "price": 2680.00,
    "originalPrice": 4399.00,
    "conditionLevel": "95新",
    "location": "东区图书馆门口面交",
    "stock": 1,
    "viewCount": 42,
    "status": 1,
    "createTime": "2026-12-18 15:00:00",
    "updateTime": "2026-12-18 15:00:00"
  }
  ```

### 2. 商品详情（游客可访问，浏览量自动 +1）
- **URL**：`GET /items/{id}`

### 3. 我发布的商品分页（需登录）
- **URL**：`GET /items/my`（额外支持 `status` 筛选）

### 4. 发布商品（需登录）
- **URL**：`POST /items`
- **请求体（JSON）**：
  ```json
  {
    "categoryId": 1,
    "title": "索尼 WH-1000XM4 降噪耳机",
    "description": "功能完好，带原装收纳包和充电线，校内当面验货。",
    "coverImage": "/uploads/cover.jpg",
    "images": ["/uploads/cover.jpg", "/uploads/detail.jpg"],
    "price": 850.00,
    "originalPrice": 1999.00,
    "conditionLevel": "95新",
    "location": "图书馆门口",
    "stock": 1
  }
  ```
  - 必填字段：`categoryId`、`title`、`price`（>0）
  - 说明：`coverImage` 不传但 `images` 非空时，后端自动取第一张图作为封面。

### 5. 编辑 / 上下架 / 删除商品（需登录，仅本人或管理员）
- `PUT /items/{id}`：请求体同发布商品
- `PUT /items/{id}/status?status=0`：`0=下架`、`1=上架`
- `DELETE /items/{id}`：逻辑删除
- **状态限制（前端页面联动要求）**：
  - 当商品处于 `status === 2`（交易中）或 `status === 3`（已售出）时，后端会拒绝编辑（`PUT /items/{id}`）和上下架（`PUT /items/{id}/status`）请求并返回 `400` 错误提示；
  - 前端在「我的发布」商品列表及商品管理操作列中，对于 `status === 2` 或 `status === 3` 的商品**应隐藏或禁用「编辑（改价）」「上架/下架」按钮**（`status === 2` 交易中时同时禁用「删除」）。
