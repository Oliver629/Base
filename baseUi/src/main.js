import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

import App from './App.vue'
import router, { addDynamicRoutes } from './router'
import { useUserStore } from './store/user'
import permission from './directive/permission'
import './styles/index.css'

async function bootstrap() {
  const app = createApp(App)

  // Pinia 必须先于 router 安装，路由守卫里才能拿 store
  app.use(createPinia())
  app.use(ElementPlus)
  Object.entries(ElementPlusIconsVue).forEach(([name, component]) => {
    app.component(name, component)
  })
  app.directive('permission', permission)

  const userStore = useUserStore()
  if (userStore.token && !userStore.userInfo) {
    try {
      await userStore.loadProfile()
    } catch {
      await userStore.logout()
    }
  }
  if (userStore.token) {
    userStore.ensureFallbackMenus()
  }

  // 刷新页面时按本地缓存的菜单重建动态路由
  const fallbackMenu = {
    id: 0,
    menuType: 'C',
    path: '/dashboard',
    component: 'dashboard/index',
    menuName: '首页',
    icon: 'House',
    permission: ''
  }
  addDynamicRoutes(userStore.menus?.length ? userStore.menus : [fallbackMenu])
  userStore.routesLoaded = true

  app.use(router)
  app.mount('#app')
}

bootstrap()
