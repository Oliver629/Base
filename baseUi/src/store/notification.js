import { defineStore } from 'pinia'
import { getUnreadCount } from '@/api/notification'
import { getUnreadMessageCount } from '@/api/message'

export const useNotificationStore = defineStore('notification', {
  state: () => ({
    unreadNotificationCount: 0,
    unreadMessageCount: 0
  }),

  getters: {
    totalUnreadCount: state => state.unreadNotificationCount + state.unreadMessageCount,
    unreadCount: state => state.unreadNotificationCount + state.unreadMessageCount
  },

  actions: {
    async refreshUnreadCount() {
      const token = localStorage.getItem('base_token')
      if (!token) {
        this.reset()
        return 0
      }
      const [noticeRes, msgRes] = await Promise.allSettled([
        getUnreadCount(),
        getUnreadMessageCount()
      ])
      if (noticeRes.status === 'fulfilled') {
        this.unreadNotificationCount = Number(noticeRes.value || 0)
      }
      if (msgRes.status === 'fulfilled') {
        this.unreadMessageCount = Number(msgRes.value || 0)
      }
      return this.unreadNotificationCount + this.unreadMessageCount
    },

    reset() {
      this.unreadNotificationCount = 0
      this.unreadMessageCount = 0
    }
  }
})
