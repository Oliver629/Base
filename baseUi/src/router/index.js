import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/index.vue'
import PortalLayout from '@/layout/PortalLayout.vue'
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
    path: '/',
    name: 'Portal',
    component: PortalLayout,
    redirect: '/market',
    children: [
      {
        path: 'market',
        name: 'Market',
        component: () => import('@/views/item/index.vue'),
        meta: { title: '校园闲置广场', public: true }
      },
      {
        path: 'market/item/:id',
        name: 'MarketItemDetail',
        component: () => import('@/views/item/detail.vue'),
        meta: { title: '商品详情', public: true }
      },
      {
        path: 'wanted',
        name: 'WantedPlaza',
        component: () => import('@/views/wanted/index.vue'),
        meta: { title: '求购广场', public: true }
      },
      {
        path: 'wanted/my',
        redirect: to => ({ path: '/profile/wanted', query: to.query })
      },
      {
        path: 'wanted/:id',
        name: 'WantedDetail',
        component: () => import('@/views/wanted/detail.vue'),
        meta: { title: '求购详情', public: true }
      },
      {
        path: 'user/:id',
        name: 'UserPublicProfile',
        component: () => import('@/views/user/public.vue'),
        meta: { title: 'TA 的主页', public: true }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        redirect: '/profile/orders',
        meta: { title: '个人中心', portalAuth: true },
        children: [
          {
            path: 'orders',
            name: 'ProfileOrders',
            component: () => import('@/views/order/my.vue'),
            meta: { title: '我的订单', portalAuth: true }
          },
          {
            path: 'items',
            name: 'ProfileItems',
            component: () => import('@/views/item/my.vue'),
            meta: { title: '我的发布', portalAuth: true }
          },
          {
            path: 'wanted',
            name: 'ProfileWanted',
            component: () => import('@/views/wanted/my.vue'),
            meta: { title: '我的求购', portalAuth: true }
          },
          {
            path: 'favorites',
            name: 'ProfileFavorites',
            component: () => import('@/views/favorite/my.vue'),
            meta: { title: '我的收藏', portalAuth: true }
          },
          {
            path: 'notifications',
            redirect: to => ({ path: '/messages', query: to.query })
          },
          {
            path: 'settings',
            name: 'ProfileSettings',
            component: () => import('@/views/profile/settings.vue'),
            meta: { title: '账号设置', portalAuth: true }
          }
        ]
      },
      {
        path: 'messages',
        name: 'Messages',
        component: () => import('@/views/notification/index.vue'),
        meta: { title: '消息中心', portalAuth: true }
      },
      {
        path: 'my-items',
        redirect: to => ({ path: '/profile/items', query: to.query })
      },
      {
        path: 'my-favorites',
        redirect: to => ({ path: '/profile/favorites', query: to.query })
      },
      {
        path: 'my-orders',
        redirect: to => ({ path: '/profile/orders', query: to.query })
      },
      {
        path: 'order/pay-result',
        name: 'OrderPayResult',
        component: () => import('@/views/order/payResult.vue'),
        meta: { title: '支付结果', portalAuth: true }
      }
    ]
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/404',
    name: 'NotFound',
    component: () => import('@/views/404.vue'),
    meta: { title: '404', public: true }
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
      path: '/backend',
      name: 'Layout',
      component: Layout,
      children: []
    })
  }
}

/** 后端返回菜单 -> 前端路由。带前导 / 直接挂在根路径下，避免与前台门户 / 冲突。 */
export function buildRoutes(menus) {
  return (menus || [])
    .filter(menu => menu.menuType === 'C' && menu.path)
    .map(menu => ({
      path: menu.path.startsWith('/') ? menu.path : `/${menu.path}`,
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

  // 公开页面（如前台广场、商品详情、登录页）允许游客直接访问
  if (to.meta?.public || to.path === '/login') {
    next()
    return
  }
  if (!userStore.token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  // 访问后台管理路由时，校验是否拥有后台管理权限码（普通用户拦截回前台）
  const ADMIN_PERMS = ['system:user:list', 'system:category:list', 'biz:item:manage', 'biz:order:manage', 'biz:wanted:manage']
  if (!to.meta?.portalAuth && !ADMIN_PERMS.some(code => userStore.hasPermission(code))) {
    next('/market')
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
