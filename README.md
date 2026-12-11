# Base：Spring Boot 通用毕设基准项目

一个**前后端分离、可直接本地联调、方便用 IDE AI 插件二次改造**的毕业设计底座。
它不绑定外卖/旅游/电商/博客等具体业务，只提供这些系统都需要的通用能力：登录注册、JWT、RBAC、统一响应、分页 CRUD、文件上传、接口文档、动态菜单。

```
Base/
├── baseBoot/     # 后端：Spring Boot 3.2.5 + JDK17 + MyBatis-Plus + MySQL8
├── baseUi/       # 前端：Vue3 + Vite5 + Element Plus + Pinia + Axios
├── sql/          # 数据库脚本（建库/建表/初始化 RBAC 与示例公告）
└── README.md
```

## 一、环境要求

- JDK 17
- MySQL 8（账号密码默认 `root/root`，不同则用环境变量 `DB_PASSWORD` 覆盖）
- Node.js 18+（推荐 20/22）
- Maven 3.9（IDE 内置 Maven 即可；项目未强制要求单独安装）

## 二、启动与联调

### 1. 初始化数据库

```bash
mysql -uroot -p < sql/schema.sql
mysql -uroot -p base_db < sql/data.sql
```

> `schema.sql` 会创建 `base_db` 并建表；`data.sql` 初始化角色、菜单、按钮权限和一条示例公告。
> 两个脚本都可重复执行。后端启动时也会自动执行一次 classpath 下的同名脚本。

### 2. 启动后端 baseBoot

用 IntelliJ IDEA 打开 `baseBoot`，等待 Maven 依赖下载完成，运行：

```
com.base.boot.BaseBootApplication
```

或命令行：

```bash
cd baseBoot
mvn spring-boot:run
```

- 后端端口：`8080`
- 健康检查：`http://localhost:8080/health`
- 接口文档：`http://localhost:8080/doc.html`

如果 MySQL 密码不是 `root`：

```bash
# Windows PowerShell
$env:DB_PASSWORD="你的密码"
mvn spring-boot:run
```

### 3. 启动前端 baseUi

```bash
cd baseUi
npm install
npm run dev
```

- 前端地址：`http://localhost:5173`
- Vite 已配置代理：所有 `/api` 请求转发到 `http://localhost:8080`，并自动去掉 `/api` 前缀。

## 三、联调验证清单

1. 打开 `http://localhost:5173`，登录页已预填 `admin / 123456`，点击登录。
2. 登录后应看到后台首页、用户管理、示例公告三个菜单。
3. 进入「示例公告」：新增、编辑、删除、分页查询、条件查询、图片上传都应正常工作。
4. 进入「用户管理」：可查询、编辑、启停、删除用户。
5. 退出登录，改用 `user / 123456` 登录：**用户管理菜单应消失**，只保留首页和示例公告。
6. 浏览器 Network 中 `/api/...` 请求应返回 `{ code, message, data, timestamp }` 结构。

默认账号：

| 账号 | 密码 | 角色 | 可见内容 |
|---|---|---|---|
| admin | 123456 | ADMIN | 全部菜单与按钮权限 |
| user | 123456 | USER | 首页 + 示例公告（仅列表） |

## 四、已内置的通用能力

- 登录/注册/退出/JWT 鉴权，密码 BCrypt 加密
- RBAC 三表 + 关系表：`sys_user` / `sys_role` / `sys_menu` / `sys_user_role` / `sys_role_menu`
- 后端 `@PreAuthorize` 按钮级权限，前端 `v-permission` 指令同步隐藏按钮
- 后端动态下发菜单，前端 `import.meta.glob` 自动生成路由
- 统一响应 `Result<T>`、业务异常、全局异常处理、参数校验
- MyBatis-Plus 分页、逻辑删除、条件构造器
- 本地文件上传 `/uploads/**`，后续可替换为 MinIO/OSS
- Knife4j 接口文档，支持 Bearer Token 调试

## 五、接不同毕设怎么改

核心思路：**复制「示例公告」模块，不要从零写。**

| 毕设类型 | 把示例公告改成 | 主要改动 |
|---|---|---|
| 外卖管理 | 商品/订单/分类 | 改 `sys_notice` → `sys_dish`/`sys_order`，复制 NoticeController/Service/前端 views，菜单加路由 |
| 旅游管理 | 线路/景点/预订 | 实体加价格、图片、行程字段；前端表格加图片列和详情弹窗 |
| 电商 | 商品/购物车/订单 | 复用 CRUD 样板，增加库存字段与状态机；支付先mock不要真接 |
| 博客 | 文章/分类/评论 | content 已是 TEXT，加 markdown 渲染；菜单改为文章管理/分类管理 |

标准改造步骤：

1. **数据库**：在 `sql/` 新增建表语句，在 `sys_menu` 增加菜单和按钮权限，给角色分配菜单。
2. **后端**：复制 `Notice` 实体 + `NoticeMapper` + `NoticeService` + `NoticeController`，改名改字段。
3. **前端**：复制 `src/views/notice/index.vue` 和 `src/api/notice.js`，改字段与接口路径。
4. **菜单**：只要数据库 `sys_menu.component` 指向新页面路径，前端动态路由会自动加载，无需手改 router。

## 六、常见问题

- **后端启动报数据库连接失败**：先确认 MySQL 已启动、`base_db` 已创建，密码与 `DB_PASSWORD` 一致。
- **启动报 `Invalid value type for attribute 'factoryBeanObjectType'`**：不能使用 `mybatis-plus-boot-starter`，必须用 `mybatis-plus-spring-boot3-starter`（本仓库已修复）。
- **前端 401**：token 过期或没带，清 `localStorage` 里的 `base_token` 重新登录。
- **菜单不显示**：检查 `sys_role_menu` 是否给当前角色分配了对应 `sys_menu`，且 `visible=1`。
- **上传图片不显示**：图片 URL 是 `/uploads/xxx`，前端展示时要拼上 `VITE_API_BASE`（项目里已封装 `fileUrl()`）。

详细配置见：

- `baseBoot/README.md`
- `baseUi/README.md`
