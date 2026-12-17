# baseUi 前端说明

Vue 3 + Vite 5 + Element Plus + Pinia + Axios，配合 `baseBoot` 做前后端分离联调。

## 启动

```bash
npm install
npm run dev
```

- 地址：`http://localhost:5173`
- 代理：Vite 把 `/api` 转发到 `http://localhost:8080`，并去掉 `/api` 前缀
- 生产构建：`npm run build`，产物在 `dist/`

## 目录分层

```
src/
├── api/        auth/user/notice/category/item/file 接口封装
├── directive/  v-permission 按钮权限指令
├── layout/     后台整体布局（侧边栏 + 顶栏）
├── router/     静态路由 + 根据后端菜单生成动态路由
├── store/      Pinia 登录态、用户信息、权限、菜单
├── styles/     全局样式
├── utils/      Axios 统一封装
└── views/      页面：login/dashboard/notice/category/item/system/user/404
```

## 关键约定

1. **接口路径只写在 `src/api/*.js`**，组件里不要直接写 axios URL。
2. **请求统一用 `@/utils/request`**：它自动带 `Authorization: Bearer <token>`，并把后端 `Result<T>` 拆成 `data`。
3. **菜单由后端下发**：`sys_menu.component` 填 `notice/index` 这样的路径，前端用 `import.meta.glob` 自动加载，不用改 router。
4. **按钮权限用 `v-permission="'system:notice:add'"`，数组表示任一满足即可。ADMIN 角色自动拥有全部权限。**
5. **新增列表页**：复制 `views/notice/index.vue`，改 `api/xxx.js` 和表格字段即可，这是给 AI 插件改造最友好的样板。

## 环境变量

- `.env.development`：`VITE_API_BASE=/api`
- `.env.production`：`VITE_API_BASE=/api`（生产建议 Nginx 同域转发）

图片 URL 后端返回 `/uploads/xxx`，展示时用 `fileUrl(url)` 自动拼上 `VITE_API_BASE`。

## 默认账号

登录页已预填：

- `admin / 123456`：看到全部菜单
- `user / 123456`：只看到首页和示例公告
