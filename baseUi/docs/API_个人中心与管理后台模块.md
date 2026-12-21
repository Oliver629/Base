# 前端接口对接文档：个人中心 & 管理员后台闭环模块

> 本文档供前端开发 AI 直接读取对接，涵盖：用户注册、个人资料/密码修改、管理员全量商品管理、管理后台统计看板。

---

## 一、个人中心与安大邮箱注册接口（`/auth`）

### 1. 发送安徽大学教育邮箱验证码（免登录）
- **URL**：`POST /auth/email-code`
- **鉴权**：不需要登录
- **规则**：仅支持 `@ahu.edu.cn` 结尾的安徽大学教育邮箱，同一邮箱 60 秒冷却，验证码 5 分钟内有效。
- **请求体（JSON）**：
  ```json
  {
    "email": "zhangsan@ahu.edu.cn"
  }
  ```
- **响应（`EmailCodeVO`）**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "mock": true,
      "mockCode": "482910",
      "expireMinutes": 5,
      "cooldownSeconds": 60
    }
  }
  ```
- **前端提示建议**：当 `data.mock === true` 时，前端可直接提示“测试模式验证码：482910（正式环境将发送至您的安大邮箱）”；当 `mock === false` 时提示“验证码已发送至您的安大邮箱，请注意查收”。

### 2. 安大教育邮箱注册（免登录，方案 A：邮箱即登录账号）
- **URL**：`POST /auth/register`
- **鉴权**：不需要登录
- **重要变化**：前端注册表单**不再需要填写 `username`**，改为填写 `email`（必须 `@ahu.edu.cn`）+ `code`（6 位验证码）+ `password`，注册成功后系统自动把该安大邮箱设为登录账号 `username`！
- **登录页兼容说明**：登录接口 `POST /auth/login` 字段仍为 `{ username, password }`，前端登录框提示可改为 `请输入安大教育邮箱或测试账号`（老测试账号 `admin`/`user1` 与新注册的 `xxx@ahu.edu.cn` 均可直接登录）。
- **请求体（JSON）**：
  ```json
  {
    "email": "zhangsan@ahu.edu.cn",
    "code": "482910",
    "password": "123456",
    "nickname": "张三",
    "phone": "13800138000"
  }
  ```
  - 必填：`email`（必须 `@ahu.edu.cn`）、`code`（4~10 位）、`password`（6~64 位）
  - 选填：`nickname`（不传默认取邮箱 `@` 前缀）、`phone`
- **响应**：`Result<Long>`（新建用户 `id`）

### 3. 修改个人基础资料（需登录）
- **URL**：`PUT /auth/profile`
- **鉴权**：需要登录（`USER` / `ADMIN` 均可修改自己资料）
- **说明**：头像可先调 `POST /files/upload` 上传图片拿到 `/uploads/xxx.jpg`，再传给本接口的 `avatar` 字段。
- **请求体（JSON）**：
  ```json
  {
    "nickname": "爱学习的同学",
    "avatar": "/uploads/avatar123.jpg",
    "email": "stu@example.com",
    "phone": "13800138000"
  }
  ```
  - 必填：`nickname`（最长 64 字符）
  - 选填：`avatar`、`email`（需合法邮箱格式）、`phone`
- **响应**：返回最新 `Result<UserInfoVO>`（前端可直接用返回的 `data` 覆盖更新 `userStore.userInfo`）。

### 4. 修改当前用户密码（需登录）
- **URL**：`PUT /auth/password`
- **鉴权**：需要登录
- **请求体（JSON）**：
  ```json
  {
    "oldPassword": "123456",
    "newPassword": "newpass123"
  }
  ```
  - 校验规则：`oldPassword` 必填；`newPassword` 必填且长度 6~64 位，不能与原密码相同；原密码错误返回 `code=400, message="原密码不正确"`。
- **响应**：`Result<Boolean>`（建议改密成功后提示重新登录或保持当前态）。

### 5. 忘记密码：发送重置验证码（免登录）
- **URL**：`POST /auth/password/reset-code`
- **鉴权**：不需要登录
- **说明**：在登录页点击“忘记密码”后调用。校验邮箱为 `@ahu.edu.cn` 且该账号已注册启用，发送 6 位重置验证码（60 秒冷却，5 分钟有效）。
- **请求体（JSON）**：
  ```json
  {
    "email": "zhangsan@ahu.edu.cn"
  }
  ```
- **响应（`EmailCodeVO`）**：与注册验证码结构一致（`{ mock, mockCode, expireMinutes, cooldownSeconds }`）。

### 6. 忘记密码：通过邮箱验证码重置新密码（免登录）
- **URL**：`POST /auth/password/reset`
- **鉴权**：不需要登录
- **请求体（JSON）**：
  ```json
  {
    "email": "zhangsan@ahu.edu.cn",
    "code": "482910",
    "newPassword": "newpass123"
  }
  ```
  - 必填：`email`（`@ahu.edu.cn`）、`code`（4~10 位）、`newPassword`（6~64 位）
- **响应**：`Result<Boolean>`（成功后前端提示“密码重置成功，请使用新密码登录”并切回登录表单）。

- **前端登录页需要做的操作**：
  1. 在登录表单下方增加 **「忘记密码？」** 入口（点击打开弹窗或切换到重置密码视图）。
  2. 重置密码表单包含：安大教育邮箱输入框 + 【获取验证码】按钮（带 60 秒倒计时，若返回 `mock === true` 则提示 `mockCode`）+ 验证码输入框 + 新密码输入框（及前端确认新密码框）+ 【确认重置】按钮。
  3. 提交 `POST /auth/password/reset` 成功后自动跳回登录页并可自动填充邮箱。

---

## 二、管理员全量商品管理接口（`/items/admin`）

### 1. 分页查询全平台商品（含下架/交易中/已售出，仅管理员）
- **URL**：`GET /items/admin`
- **鉴权**：需要登录 + `ADMIN` 角色
- **Query 参数**（均选填）：
  | 参数名 | 类型 | 说明 |
  |---|---|---|
  | `page` | Integer | 页码，默认 `1` |
  | `size` | Integer | 每页条数，默认 `10` |
  | `keyword` | String | 关键词（模糊搜标题和描述） |
  | `categoryId` | Long | 分类 id |
  | `status` | Integer | `0=已下架`、`1=上架(在售)`、`2=交易中`、`3=已售出`（不传查全部状态） |
  | `sellerId` | Long | 卖家 id |
  | `minPrice` | Number | 最低价 |
  | `maxPrice` | Number | 最高价 |
  | `sortBy` | String | `latest` / `price_asc` / `price_desc` / `views` |
- **响应**：`Result<IPage<ItemVO>>`（与 `GET /items` 返回结构一致）
- **管理员操作复用现有接口**：
  - 强制下架 / 恢复上架：`PUT /items/{id}/status?status=0` 或 `1`
  - 删除违规商品：`DELETE /items/{id}`

### 2. 对应动态菜单路由（已在 `data.sql` 与 `sql/biz_admin_menu.sql` 预置）
| `menu_name` | `path` | `component` | `permission` | 可见角色 |
|---|---|---|---|---|
| 商品管理 | `/item/manage` | `item/manage` | `biz:item:manage` | 仅 `ADMIN` |

---

## 三、管理员统计看板接口（`/dashboard/stats`）

### 1. 获取平台统计与图表数据（仅管理员）
- **URL**：`GET /dashboard/stats`
- **鉴权**：需要登录 + `ADMIN` 角色
- **响应示例（`DashboardStatsVO`）**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "userCount": 12,
      "onSaleItemCount": 18,
      "totalItemCount": 25,
      "totalOrderCount": 14,
      "paidOrderCount": 9,
      "completedOrderCount": 6,
      "totalGmv": 5420.00,
      "categoryStats": [
        { "categoryId": 1, "categoryName": "数码电子", "itemCount": 8 },
        { "categoryId": 2, "categoryName": "教材书籍", "itemCount": 6 }
      ],
      "orderStatusStats": [
        { "status": 0, "label": "待支付", "count": 2 },
        { "status": 1, "label": "待交付", "count": 1 },
        { "status": 2, "label": "待收货", "count": 2 },
        { "status": 4, "label": "已完成", "count": 6 },
        { "status": 5, "label": "已取消", "count": 3 }
      ],
      "dailyTrends": [
        { "date": "2026-12-15", "orderCount": 1, "amount": 68.00 },
        { "date": "2026-12-16", "orderCount": 2, "amount": 790.00 },
        { "date": "2026-12-17", "orderCount": 0, "amount": 0 },
        { "date": "2026-12-18", "orderCount": 3, "amount": 2680.00 },
        { "date": "2026-12-19", "orderCount": 1, "amount": 350.00 },
        { "date": "2026-12-20", "orderCount": 2, "amount": 850.00 },
        { "date": "2026-12-21", "orderCount": 5, "amount": 682.00 }
      ]
    }
  }
  ```
- **前端展示建议**（对应 `views/dashboard/index.vue`）：
  - 顶部 4 张统计卡片：注册用户数（`userCount`）、在售/总商品数（`onSaleItemCount / totalItemCount`）、累计订单/已付款订单（`totalOrderCount / paidOrderCount`）、平台成交总额（`totalGmv`）。
  - 图表区：`dailyTrends` 渲染近 7 天订单量与成交额折线/柱状图；`categoryStats` 和 `orderStatusStats` 渲染饼图。
