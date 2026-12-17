import { defineStore } from 'pinia'
import { login, getMe, getMenus, logout as logoutApi } from '@/api/auth'

function readJson(key, fallback) {
  try {
    const parsed = JSON.parse(localStorage.getItem(key) || '')
    return parsed ?? fallback
  } catch {
    return fallback
  }
}

/** 登录态、用户信息、权限、动态菜单都在这里，改造时不要散落到组件里。 */
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('base_token') || '',
    userInfo: readJson('base_user', null),
    menus: readJson('base_menus', []),
    routesLoaded: false
  }),

  getters: {
    roles: state => state.userInfo?.roles || [],
    permissions: state => state.userInfo?.permissions || [],
    hasPermission: state => code => {
      if (!code) return true
      if (state.userInfo?.roles?.includes('ADMIN')) return true
      return (state.userInfo?.permissions || []).includes(code)
    }
  },

  actions: {
    ensureFallbackMenus() {
      const menus = [...(this.menus || [])]
      const marketMenus = [
        { id: 10004, menuType: 'C', path: '/item', component: 'item/index', menuName: '闲置市场', icon: 'Goods', permission: '', visible: 1, sort: 4 },
        { id: 10005, menuType: 'C', path: '/item/my', component: 'item/my', menuName: '我的发布', icon: 'Sell', permission: '', visible: 1, sort: 5 }
      ]

      if (this.roles.includes('ADMIN')) {
        marketMenus.push({
          id: 10006,
          menuType: 'C',
          path: '/category',
          component: 'category/index',
          menuName: '分类管理',
          icon: 'Grid',
          permission: '',
          visible: 1,
          sort: 6
        })
      }

      marketMenus.forEach(menu => {
        if (!menus.some(current => current.path === menu.path)) {
          menus.push(menu)
        }
      })
      menus.sort((a, b) => (a.sort || 0) - (b.sort || 0))
      this.menus = menus
      localStorage.setItem('base_menus', JSON.stringify(menus))
    },

    setToken(token) {
      this.token = token
      localStorage.setItem('base_token', token)
    },

    async login(payload) {
      const data = await login(payload)
      this.setToken(data.token)
      await this.loadProfile()
      return data
    },

    async loadProfile() {
      const info = await getMe()
      this.userInfo = info
      localStorage.setItem('base_user', JSON.stringify(info))
      const menus = await getMenus()
      this.menus = menus || []
      this.ensureFallbackMenus()
      return info
    },

    async logout() {
      try {
        await logoutApi()
      } catch {
        // 退出接口失败也要清本地状态
      }
      this.token = ''
      this.userInfo = null
      this.menus = []
      this.routesLoaded = false
      localStorage.removeItem('base_token')
      localStorage.removeItem('base_user')
      localStorage.removeItem('base_menus')
    }
  }
})
