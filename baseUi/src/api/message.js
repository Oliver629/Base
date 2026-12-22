import request from '@/utils/request'

export function sendMessage(data) {
  return request.post('/messages', data)
}

export function listConversations() {
  return request.get('/messages/conversations')
}

export function getChatWithUser(peerUserId) {
  return request.get(`/messages/with/${peerUserId}`)
}

export function getUnreadMessageCount() {
  return request.get('/messages/unread-count')
}
