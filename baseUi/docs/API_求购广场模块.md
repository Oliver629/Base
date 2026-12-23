# 求购广场模块（Wanted Marketplace）前端对接文档

> 本文档对应后端 `WantedController`（路由前缀 `/wanted`），用于前端开发「求购广场」「求购详情与报价撮合」「我的求购」「后台求购管理」页面。

---

## 一、基础约定

- **统一响应体 `Result<T>`**：`code == 200` 表示成功，`msg` 为提示信息，`data` 为业务数据。
- **分页结构 `IPage<T>`**：包含 `records`（列表）、`total`（总条数）、`size`（每页条数）、`current`（当前页）、`pages`（总页数）。
- **求购状态字典 `status`**：
  - `0`：已关闭
  - `1`：求购中（默认展示）
  - `2`：已求到
- **排序参数 `sortBy`**：
  - `latest`：最新发布（默认）
  - `price_desc`：心理预期价从高到低
  - `price_asc`：心理预期价从低到高
  - `views`：浏览量降序

---

## 二、数据结构说明

### 1. 求购帖子视图对象 `WantedVO`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `Long` | 求购帖 ID |
| `buyerId` | `Long` | 求购人用户 ID |
| `buyerNickname` | `String` | 求购人昵称 |
| `buyerAvatar` | `String` | 求购人头像 URL |
| `buyerCampusVerified` | `Integer` | 是否校园认证（`1` 已认证 / `0` 未认证） |
| `categoryId` | `Long` | 分类 ID |
| `categoryName` | `String` | 分类名称 |
| `title` | `String` | 求购标题 |
| `description` | `String` | 详细要求描述（成色、配置、期望型号等） |
| `referenceImage` | `String` | 参考图 URL（可为空） |
| `expectedPrice` | `BigDecimal` | 心理预期价（可选，为空时前端展示“价格私聊”） |
| `location` | `String` | 期望交易地点（如“南区食堂门口”） |
| `status` | `Integer` | 状态：`0=已关闭 1=求购中 2=已求到` |
| `viewCount` | `Integer` | 浏览量 |
| `offerCount` | `Integer` | 当前收到的报价条数 |
| `createTime` | `String` | 发布时间 |
| `updateTime` | `String` | 更新时间 |

### 2. 报价/供货视图对象 `WantedOfferVO`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `Long` | 报价 ID |
| `wantedId` | `Long` | 所属求购帖 ID |
| `sellerId` | `Long` | 报价卖家用户 ID |
| `sellerNickname` | `String` | 卖家昵称 |
| `sellerAvatar` | `String` | 卖家头像 URL |
| `sellerCampusVerified` | `Integer` | 卖家是否校园认证 |
| `itemId` | `Long` | 关联的闲置商品 ID（可选，卖家未关联已发布商品时为 `null`） |
| `itemTitle` | `String` | 关联商品标题（`itemId` 不为空时返回） |
| `itemCover` | `String` | 关联商品封面图（`itemId` 不为空时返回） |
| `itemPrice` | `BigDecimal` | 关联商品当前标价（`itemId` 不为空时返回） |
| `itemStatus` | `Integer` | 关联商品状态（`itemId` 不为空时返回，如 `1=在售`） |
| `offerPrice` | `BigDecimal` | 本次报价金额 |
| `message` | `String` | 报价留言/成色说明 |
| `createTime` | `String` | 报价时间 |

---

## 三、接口列表

### 1. 分页查询求购广场（公开）

- **URL**：`GET /wanted`
- **权限**：公开访问（无需登录）
- **Query 参数**：
  - `page`（可选，默认 `1`）
  - `size`（可选，默认 `10`）
  - `keyword`（可选，模糊匹配标题/描述）
  - `categoryId`（可选，分类筛选）
  - `buyerId`（可选，筛选某位用户的求购）
  - `status`（可选，默认 `1` 即“求购中”）
  - `sortBy`（可选：`latest` / `price_desc` / `price_asc` / `views`）
- **响应**：`Result<IPage<WantedVO>>`

---

### 2. 我的求购列表（需登录）

- **URL**：`GET /wanted/my`
- **权限**：已登录用户（自动绑定当前登录用户的 `buyerId`）
- **Query 参数**：同 `GET /wanted`（`page`、`size`、`keyword`、`categoryId`、`status`、`sortBy`，可查看全部状态包括已关闭/已求到）
- **响应**：`Result<IPage<WantedVO>>`

---

### 3. 管理员分页查询全量求购（管理员）

- **URL**：`GET /wanted/admin`
- **权限**：`@PreAuthorize("hasRole('ADMIN')")`
- **Query 参数**：同 `GET /wanted`
- **响应**：`Result<IPage<WantedVO>>`

---

### 4. 查询求购详情（公开，已关闭仅本人/管理员可见）

- **URL**：`GET /wanted/{id}`
- **权限**：公开（若帖子 `status == 0` 已关闭，则仅发布者本人或管理员可查看）
- **副作用**：每次访问自动将帖子 `viewCount + 1`
- **响应**：`Result<WantedVO>`

---

### 5. 发布求购帖（需登录）

- **URL**：`POST /wanted`
- **权限**：已登录用户
- **Body（JSON，`WantedSaveRequest`）**：

```json
{
  "categoryId": 2,
  "title": "求购《数据结构与算法》教材",
  "description": "9成新以上，无大面积涂画，最好带课后习题答案",
  "referenceImage": "https://example.com/book.jpg",
  "expectedPrice": 25.00,
  "location": "磬苑校区南门"
}
```

- **响应**：`Result<Long>`（返回新建求购帖 `id`）

---

### 6. 编辑求购帖（发布者本人或管理员）

- **URL**：`PUT /wanted/{id}`
- **权限**：发布者本人或管理员
- **Body（JSON）**：同 `WantedSaveRequest`
- **响应**：`Result<Boolean>`

---

### 7. 修改求购状态（发布者本人或管理员）

- **URL**：`PUT /wanted/{id}/status?status=2`
- **权限**：发布者本人或管理员
- **Query 参数**：`status`（必填，`0=已关闭`、`1=求购中`、`2=已求到`）
- **响应**：`Result<Boolean>`

---

### 8. 删除求购帖（发布者本人或管理员）

- **URL**：`DELETE /wanted/{id}`
- **权限**：发布者本人或管理员（逻辑删除帖子及其下的所有报价）
- **响应**：`Result<Boolean>`

---

### 9. 查询某条求购下的报价列表（公开）

- **URL**：`GET /wanted/{id}/offers`
- **权限**：公开访问
- **响应**：`Result<List<WantedOfferVO>>`

---

### 10. 卖家提交报价/供货意向（需登录）

- **URL**：`POST /wanted/offers`
- **权限**：已登录用户
- **业务规则校验**：
  - 不能对自己的求购帖报价；
  - 同一用户在同一求购帖下只能保留一条有效报价，重复提交会返回 `400` 提示（如需修改报价需先删除原报价再提交）；
  - 仅 `status == 1`（求购中）的帖子允许报价；
  - 若传入 `itemId`（可选，关联卖家自己的在售闲置商品），该商品必须属于当前登录卖家且状态为在售（`status == 1`）；
  - 提交成功后，后端会自动向求购人发送站内消息通知（`type = "WANTED"`，`bizId = String.valueOf(wantedId)`）。
- **Body（JSON，`WantedOfferCreateRequest`）**：

```json
{
  "wantedId": 1,
  "itemId": 12,
  "offerPrice": 22.00,
  "message": "我有一本九成新，今天下午可在南门交易"
}
```

- **响应**：`Result<WantedOfferVO>`

---

### 11. 删除报价（报价卖家、求购发布者或管理员）

- **URL**：`DELETE /wanted/offers/{offerId}`
- **权限**：报价发起人、所属求购帖的发布者、或管理员
- **响应**：`Result<Boolean>`

---

## 四、站内消息通知跳转约定

当卖家提交报价时，求购人会收到一条站内通知（`Notification`）：
- `type`：`"WANTED"`
- `title`：`"你的求购收到新报价"`
- `bizId`：求购帖 `id`（字符串形式）

**前端处理建议**：
在站内消息列表中，当 `notification.type === 'WANTED'` 且 `notification.bizId` 存在时，点击该通知跳转至求购详情页：
```js
router.push(`/wanted/${notification.bizId}`)
```

---

## 五、前端页面与路由规划建议

1. **求购广场页面（`/wanted`）**
   - 顶部提供：搜索框（`keyword`）、分类筛选（`categoryId`）、排序切换（`latest` / `price_desc` / `price_asc` / `views`）、以及「发布求购」按钮。
   - 卡片展示：标题、心理预期价（`expectedPrice` 有值时展示 `预期 ¥xxx`，为空时展示 `价格私聊`）、交易地点、求购人头像/昵称/校园认证标识、报价数 `offerCount`、浏览量 `viewCount`。
2. **求购详情与报价撮合页（`/wanted/:id`）**
   - 展示完整求购要求、参考图、状态标签（`0/1/2`）。
   - **求购人本人视角**：可编辑求购、切换状态（「标记为已求到 `status=2`」/「关闭求购 `status=0`」/「重新开启 `status=1`」）、查看所有卖家报价、删除无效报价，并可点击报价卖家头像进入个人主页或发起私聊（若报价关联了 `itemId`，可直接带 `itemId` 跳转商品详情或带着该商品发起私聊）。
   - **其他用户（卖家）视角**：当帖子为 `status === 1` 时，展示「我来供货 / 报价」表单，支持填写 `offerPrice`、`message`，并可下拉选择自己已发布的在售闲置商品（`itemId`，可选）一键关联报价。
3. **发布/我的求购页（`/wanted/my`）**
   - 在个人中心或顶部导航提供「我的求购」入口，调用 `GET /wanted/my` 管理自己发布的求购帖。
4. **管理员后台「求购管理」（`id=10` 菜单）**
   - 数据库 `sys_menu` 已预置菜单：`id=10`，`name='求购管理'`，`path='/wanted/manage'`，`component='wanted/manage'`，`permission='biz:wanted:manage'`。
   - 前端管理端对应新增 `src/views/wanted/manage/index.vue`（或按项目组件路径约定放置），调用 `GET /wanted/admin`、`PUT /wanted/{id}/status`、`DELETE /wanted/{id}` 进行全量求购帖巡检与下架/删除管理。
