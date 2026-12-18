# 前端接口对接文档：二手交易订单 & 支付宝沙箱支付模块

> 本文档供前端开发 AI 直接读取对接，所有路径、入参、出参字段与状态机均与后端代码 100% 一致（纯二手闲置交易，无租赁与押金）。

---

## 一、交易流转与状态字典

### 1. 标准交易流程
1. 买家下单 `POST /orders` → 订单 `status=0(待支付)`、`payStatus=0(未支付)`，同时商品库存原子扣减。
2. 买家发起支付宝收银台支付 `POST /pay/alipay/pay/{orderNo}` → 跳转支付宝沙箱付款。
3. 付款完成后（跳回前端结果页或调用 `POST /pay/alipay/sync/{orderNo}`）→ `payStatus=1`，订单自动推进为 `status=1(待交付)`。
4. 卖家交付/发货 `POST /orders/{orderNo}/deliver` → `status=2(待收货)`。
5. 买家确认收货 `POST /orders/{orderNo}/confirm-receive` → `status=4(已完成)`，商品库存为 0 时自动变为 `status=3(已售出)`。
6. **取消与超时关单**：`status=0`（待支付）或 `status=1`（待交付）时可取消（超过 15 分钟未付，后端也会自动关闭）。取消时若已付款，后端**自动调支付宝原路全额退款**（`payStatus=2`），并恢复商品上架。

### 2. 状态码字典

#### `status`（订单主状态）
| 值 | 含义 | 前端建议操作按钮 |
|---|---|---|
| `0` | 待支付 | 买家侧：若 `needPay=true` 显示【去支付】、【取消订单】与倒计时 `expireTime` |
| `1` | 待交付 | 卖家侧：【确认交付/发货】；买/卖家侧：【取消并退款】 |
| `2` | 待收货 | 买家侧：【确认收货】 |
| `4` | 已完成 | 展示完成时间 `finishTime` |
| `5` | 已取消 | 展示取消原因及退款状态 |

#### `payStatus`（支付状态）
| 值 | 含义 |
|---|---|
| `0` | 未支付 |
| `1` | 已支付 |
| `2` | 已全额退款 |

---

## 二、订单接口（`/orders`，全部需登录携带 `Authorization: Bearer <token>`）

### 1. 创建订单
- **URL**：`POST /orders`
- **请求体**：
  ```json
  {
    "itemId": 1,
    "contactName": "张同学",
    "contactPhone": "13800138000",
    "remark": "今晚7点东区图书馆门口面交"
  }
  ```
- **响应**：`Result<OrderVO>`

### 2. 我买到的 / 我卖出的 / 管理员订单分页
- **我买到的**：`GET /orders/bought`
- **我卖出的**：`GET /orders/sold`
- **全平台订单（仅 `ADMIN`）**：`GET /orders/admin`
- **Query 参数**（均选填）：`page`（默认 1）、`size`（默认 10）、`orderNo`、`keyword`（搜商品标题）、`status`（0/1/2/4/5）
- **响应**：`Result<IPage<OrderVO>>`

### 3. 订单详情
- **URL**：`GET /orders/{orderNo}`
- **响应 `OrderVO` 示例**：
  ```json
  {
    "id": 1,
    "orderNo": "ORD202612181030001234",
    "itemId": 1,
    "itemTitle": "iPad Air 5 64G 深空灰（带原装笔）",
    "itemCover": "/uploads/xxx.jpg",
    "buyerId": 2,
    "buyerNickname": "普通用户",
    "buyerAvatar": null,
    "sellerId": 1,
    "sellerNickname": "系统管理员",
    "sellerAvatar": null,
    "unitPrice": 2680.00,
    "payAmount": 2680.00,
    "totalAmount": 2680.00,
    "contactName": "张同学",
    "contactPhone": "13800138000",
    "remark": "今晚7点东区图书馆门口面交",
    "status": 0,
    "payStatus": 0,
    "payTradeNo": null,
    "payTime": null,
    "refundAmount": 0.00,
    "refundTime": null,
    "needPay": true,
    "expireTime": "2026-12-18 10:45:00",
    "deliverTime": null,
    "finishTime": null,
    "cancelTime": null,
    "cancelReason": null,
    "createTime": "2026-12-18 10:30:00",
    "updateTime": "2026-12-18 10:30:00"
  }
  ```

### 4. 取消订单（已付款自动原路退款）
- **URL**：`POST /orders/{orderNo}/cancel`
- **请求体（可选）**：`{ "reason": "计划有变，暂不购买" }`
- **响应**：最新 `Result<OrderVO>`

### 5. 卖家确认交付 / 发货
- **URL**：`POST /orders/{orderNo}/deliver`（要求 `status === 1`）
- **响应**：最新 `Result<OrderVO>`

### 6. 买家确认收货完结订单
- **URL**：`POST /orders/{orderNo}/confirm-receive`（要求 `status === 2`）
- **响应**：最新 `Result<OrderVO>`

---

## 三、支付宝支付接口（`/pay/alipay`）

### 1. 发起支付宝支付（跳转收银台）
- **URL**：`POST /pay/alipay/pay/{orderNo}?channel=PAGE`
  - `channel`：`PAGE`（默认，电脑网站收银台）或 `WAP`（手机 H5 收银台）
- **鉴权**：需登录（仅买家本人）
- **响应 `PayInitiateVO`**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "orderNo": "ORD202612181030001234",
      "outTradeNo": "PAYORD202612181030001234",
      "channel": "PAGE",
      "payAmount": 2680.00,
      "formHtml": "<form name=\"punchout_form\" method=\"post\" action=\"https://openapi-sandbox.dl.alipaydev.com/gateway.do?...\">...</form><script>document.forms[0].submit();</script>"
    }
  }
  ```
- **前端标准跳转写法**：
  ```js
  const div = document.createElement('div')
  div.innerHTML = res.data.formHtml
  document.body.appendChild(div)
  div.querySelector('form').submit()
  ```
- **付款完成跳回说明**：
  付款完成后支付宝跳回后端 `GET /pay/alipay/return`，后端查单同步后 302 重定向到 `http://localhost:5173/order/pay-result?orderNo=ORDxxxx`。前端请在该页面调一次下方 `POST /pay/alipay/sync/{orderNo}` 确认结果并展示。

### 2. 主动同步订单支付状态
- **URL**：`POST /pay/alipay/sync/{orderNo}`
- **鉴权**：需登录（买家、卖家或管理员）
- **作用**：后端直接向支付宝网关核实支付结果并落库（本地无内网穿透也可 100% 同步状态）。
- **响应**：最新 `Result<OrderVO>`

---

## 四、新增动态菜单路由

| `menu_name` | `path` | `component` | 可见角色 |
|---|---|---|---|
| 我的订单 | `/order/my` | `order/my` | `USER`、`ADMIN` |
| 订单管理 | `/order/manage` | `order/manage` | 仅 `ADMIN` |

另需注册隐藏路由 `/order/pay-result` 承接支付宝支付完跳回结果页。
