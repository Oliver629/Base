import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/index.vue'
import { useUserStore } from '@/store/user'

/** 用 Vite 的 glob 自动收集所有页面，新增页面不用手改这里。 */
const pageModules = import.meta.glob('/src/views/**/*.vue')

function resolveComponent(component) {
  if (!component) return () => import('@/views/dashboard/index.vue')
  const key = `/src/views/${component}.vue`
  return pageModules[key] || (() => import('@/views/404.vue'))
}

export const constantRoutes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/404',
    name: 'NotFound',
    component: () => import('@/views/404.vue'),
    meta: { title: '404' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes: constantRoutes
})

/** 保证后台布局父路由只注册一次，之后动态菜单都作为它的 children 加进去。 */
function ensureLayoutRoute() {
  if (!router.hasRoute('Layout')) {
    router.addRoute({
      path: '/',
      name: 'Layout',
      component: Layout,
      children: [
        { path: '', name: 'Home', redirect: '/dashboard' }
      ]
    })
  }
}

/** 后端返回菜单 -> 前端路由。改造业务时只要改数据库菜单的 component 字段即可。 */
export function buildRoutes(menus) {
  return (menus || [])
    .filter(menu => menu.menuType === 'C' && menu.path)
    .map(menu => ({
      path: menu.path.replace(/^\//, ''),
      name: `menu-${menu.id}`,
      component: resolveComponent(menu.component),
      meta: {
        title: menu.menuName,
        icon: menu.icon,
        permission: menu.permission
      }
    }))
}

export function addDynamicRoutes(menus) {
  ensureLayoutRoute()
  buildRoutes(menus).forEach(route => {
    if (!router.hasRoute(route.name)) {
      router.addRoute('Layout', route)
    }
  })
  if (!router.hasRoute('catch-all')) {
    router.addRoute({ path: '/:pathMatch(.*)*', name: 'catch-all', redirect: '/404' })
  }
}

router.beforeEach((to, from, next) => {
  const userStore = useUserStore()

  if (to.path === '/login') {
    next()
    return
  }
  if (!userStore.token) {
    next('/login')
    return
  }
  if (!userStore.routesLoaded) {
    let menus = userStore.menus || []
    if (!menus.some(menu => menu.path === '/dashboard')) {
      menus = [
        {
          id: 0,
          menuType: 'C',
          path: '/dashboard',
          component: 'dashboard/index',
          menuName: '首页',
          icon: 'House',
          permission: ''
        },
        ...menus
      ]
    }
    addDynamicRoutes(menus)
    userStore.routesLoaded = true
    next({ ...to, replace: true })
    return
  }
  next()
})

export default router
