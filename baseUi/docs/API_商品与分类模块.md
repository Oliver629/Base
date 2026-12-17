# 前端接口对接文档：商品分类 & 二手闲置/租赁模块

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
     "timestamp": "2026-12-17 09:00:00"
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
       "total": 5,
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

## 二、枚举字典（前端展示与筛选必填）

### 1. `tradeType`（交易类型）
| 值 | 含义 | 说明 |
|---|---|---|
| `1` | 二手售卖 | `price` 为售卖总价，`deposit` 固定为 `0.00` |
| `2` | 闲置租赁 | `price` 为**日租金**，`deposit` 为押金 |

### 2. `status`（商品状态）
| 值 | 含义 | 是否公开展示 |
|---|---|---|
| `0` | 已下架 | 否（仅卖家本人“我的发布”和管理员可见） |
| `1` | 上架中（在售/可租） | **是** |
| `2` | 交易中 / 已租出 | 否 |
| `3` | 已售出 | 否 |

---

## 三、商品分类接口（`/categories`）

### 1. 查询启用中的分类列表（游客可访问）
- **URL**：`GET /categories`
- **鉴权**：不需要登录
- **用途**：前台首页分类筛选栏、发布商品页分类下拉框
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
        "createTime": "2026-12-17 08:40:00",
        "updateTime": "2026-12-17 08:40:00"
      }
    ]
  }
  ```

### 2. 查询全部分类（含停用，仅管理员）
- **URL**：`GET /categories/all`
- **鉴权**：需要登录 + `ADMIN` 角色

### 3. 新增分类（仅管理员）
- **URL**：`POST /categories`
- **鉴权**：需要登录 + `ADMIN` 角色
- **请求体（JSON）**：
  ```json
  {
    "name": "乐器影音",
    "icon": "Headset",
    "sort": 7,
    "status": 1
  }
  ```
  - `name`：必填，最长 64 字符
  - `icon`、`sort`（默认 0）、`status`（`1=启用 0=停用`，默认 1）：选填
- **返回**：`data` 为新建分类 `id`（`Long`）

### 4. 修改分类（仅管理员）
- **URL**：`PUT /categories/{id}`
- **鉴权**：需要登录 + `ADMIN` 角色
- **请求体（JSON）**：同新增分类
- **返回**：`data` 为 `true` / `false`

### 5. 删除分类（仅管理员）
- **URL**：`DELETE /categories/{id}`
- **鉴权**：需要登录 + `ADMIN` 角色
- **说明**：若该分类下仍有未删除商品，接口会返回 `code=400`，`message="该分类下仍有商品，不能删除"`。

---

## 四、闲置与租赁商品接口（`/items`）

### 1. 公开分页查询在售/可租商品（游客可访问）
- **URL**：`GET /items`
- **鉴权**：不需要登录
- **Query 参数**（均选填）：
  | 参数名 | 类型 | 说明 |
  |---|---|---|
  | `page` | Integer | 页码，默认 `1` |
  | `size` | Integer | 每页条数，默认 `10` |
  | `keyword` | String | 关键词（模糊搜标题和描述） |
  | `categoryId` | Long | 分类 id |
  | `tradeType` | Integer | `1=二手售卖`，`2=闲置租赁` |
  | `minPrice` | Number | 最低价 |
  | `maxPrice` | Number | 最高价 |
  | `sortBy` | String | 排序：`latest`（默认最新）、`price_asc`、`price_desc`、`views`（热度最高） |
- **响应 `records` 单条数据结构（`ItemVO`）**：
  ```json
  {
    "id": 3,
    "sellerId": 2,
    "sellerNickname": "普通用户",
    "sellerAvatar": null,
    "categoryId": 3,
    "categoryName": "摄影器材",
    "title": "大疆 Osmo Pocket 3 口袋云台相机（日租）",
    "description": "适合毕业照、校园活动...",
    "coverImage": "/uploads/xxx.jpg",
    "images": ["/uploads/xxx.jpg", "/uploads/yyy.jpg"],
    "tradeType": 2,
    "price": 35.00,
    "deposit": 500.00,
    "originalPrice": 3499.00,
    "conditionLevel": "99新",
    "location": "学生活动中心一楼",
    "stock": 1,
    "viewCount": 67,
    "status": 1,
    "createTime": "2026-12-17 08:40:00",
    "updateTime": "2026-12-17 08:40:00"
  }
  ```

### 2. 商品详情（游客可访问，浏览量自动 +1）
- **URL**：`GET /items/{id}`
- **鉴权**：不需要登录（若已登录且为卖家本人/管理员，即使商品处于下架状态也能查看）
- **响应**：`data` 为上方 `ItemVO` 对象

### 3. 我发布的商品分页（需登录）
- **URL**：`GET /items/my`
- **鉴权**：需要登录（自动只查当前登录用户的商品）
- **Query 参数**：同 `GET /items`，额外支持传 `status`（`0/1/2/3`）按状态筛选
- **响应**：同 `GET /items` 分页结构

### 4. 发布商品（需登录）
- **URL**：`POST /items`
- **鉴权**：需要登录（后端自动绑定当前登录人为卖家，**不要传 `sellerId`**）
- **请求体（JSON）**：
  ```json
  {
    "categoryId": 1,
    "title": "索尼 WH-1000XM4 降噪耳机",
    "description": "功能完好，带原装收纳包和充电线，校内当面验货。",
    "coverImage": "/uploads/cover.jpg",
    "images": ["/uploads/cover.jpg", "/uploads/detail.jpg"],
    "tradeType": 1,
    "price": 850.00,
    "deposit": 0,
    "originalPrice": 1999.00,
    "conditionLevel": "95新",
    "location": "图书馆门口",
    "stock": 1
  }
  ```
  - 必填字段：`categoryId`、`title`、`tradeType`（1或2）、`price`（>0）
  - 说明：`coverImage` 不传但 `images` 非空时，后端自动取第一张图作为封面；`tradeType=1` 时后端强制把 `deposit` 设为 `0`。
- **返回**：`data` 为新建商品 `id`（`Long`）

### 5. 编辑商品（需登录，仅本人或管理员）
- **URL**：`PUT /items/{id}`
- **鉴权**：需要登录
- **请求体（JSON）**：同发布商品
- **返回**：`data` 为 `true` / `false`

### 6. 上架 / 下架商品（需登录，仅本人或管理员）
- **URL**：`PUT /items/{id}/status?status=0`
- **Query 参数**：`status` 必填，`0=下架`、`1=上架`
- **返回**：`data` 为 `true` / `false`

### 7. 删除商品（需登录，仅本人或管理员）
- **URL**：`DELETE /items/{id}`
- **返回**：`data` 为 `true` / `false`

---

## 五、联调测试账号（后端已自动创建）

- 管理员：`admin` / `123456`（拥有 `ADMIN` 角色，可管理分类及所有商品）
- 普通用户：`user` / `123456`（拥有 `USER` 角色，可发布与管理自己的商品，也可新注册账号）
