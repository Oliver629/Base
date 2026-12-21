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
      return (state.userInfo?.permissions || []).includes(code)
    }
  },

  actions: {
    setToken(token) {
      this.token = token
      localStorage.setItem('base_token', token)
    },

    setUserInfo(info) {
      this.userInfo = info
      if (info) {
        localStorage.setItem('base_user', JSON.stringify(info))
      } else {
        localStorage.removeItem('base_user')
      }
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
      localStorage.setItem('base_menus', JSON.stringify(this.menus))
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
