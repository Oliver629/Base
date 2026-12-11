# baseBoot 后端说明

Spring Boot 3.2.5 + JDK 17 + MyBatis-Plus 3.5.5 + MySQL 8 + Spring Security/JJWT 0.11.5 + Knife4j 4.5.0。

## 启动

```bash
mvn spring-boot:run
# 或 IDEA 运行 com.base.boot.BaseBootApplication
```

- 端口：`8080`
- 健康检查：`GET /health`
- 接口文档：`http://localhost:8080/doc.html`

数据库密码不是 `root` 时设置环境变量 `DB_PASSWORD`；JWT 密钥建议生产环境设置 `JWT_SECRET`（不少于 32 字节）。

## 目录分层

```
src/main/java/com/base/boot/
├── common/       Result 统一响应
├── config/       Security、Web、Knife4j、DataInitializer
├── controller/   Auth/User/Notice/File/Health
├── dto/          请求参数
├── entity/       数据库实体
├── exception/    业务异常 + 全局异常处理
├── mapper/       MyBatis-Plus Mapper + 自定义 SQL
├── security/     JWT 工具、过滤器、UserDetailsService
├── service/      接口 + impl
├── utils/        通用工具
└── vo/           返回视图对象（不含 password）
```

## 关键约定

1. **所有接口返回 `Result<T>`**，`code=200` 才是成功，前端只认这个结构。
2. **不要直接返回 `User` 实体**，用 `UserVO` / `UserInfoVO`，避免密码泄露。
3. **新增业务模块的标准顺序**：建表 SQL → Entity → Mapper → Service → Controller → 前端 API/views → `sys_menu` 加菜单。
4. **权限标识**写在 `sys_menu.permission`，后端用 `@PreAuthorize("hasAuthority('xxx')")`，前端用 `v-permission="'xxx'"`。
5. **文件上传**当前落本地 `./uploads`，通过 `/uploads/**` 访问；换 MinIO/OSS 时只改 `FileServiceImpl`。

## 配置文件

`src/main/resources/application.yml`

- `spring.datasource`：数据库连接，`${DB_PASSWORD:root}`
- `spring.sql.init`：启动时执行 `db/schema.sql` 和 `db/data.sql`
- `jwt.secret` / `jwt.expiration`：JWT 配置
- `upload.dir`：本地上传目录

`sql/` 目录是同一个 SQL 的可读副本，方便你用数据库客户端手动执行。

## 测试账号

首次启动由 `DataInitializer` 用 BCrypt 自动创建，密码均为 `123456`：

- `admin` → ADMIN 角色，全部权限
- `user` → USER 角色，仅首页与公告列表
