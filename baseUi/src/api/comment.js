import request from '@/utils/request'

export function listItemComments(itemId) {
  return request.get(`/comments/item/${itemId}`)
}

export function createComment(data) {
  return request.post('/comments', data)
}

export function deleteComment(id) {
  return request.delete(`/comments/${id}`)
}
