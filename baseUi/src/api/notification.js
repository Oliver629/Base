import request from '@/utils/request'

export function getUnreadCount() {
  return request.get('/notifications/unread-count')
}

export function pageNotifications(params) {
  return request.get('/notifications', { params })
}

export function markNotificationRead(id) {
  return request.put(`/notifications/${id}/read`)
}

export function markAllNotificationsRead() {
  return request.put('/notifications/read-all')
}

