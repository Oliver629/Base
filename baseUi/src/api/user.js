import request from '@/utils/request'

export function pageUsers(params) {
  return request.get('/users', { params })
}

export function updateUser(id, data) {
  return request.put(`/users/${id}`, data)
}

export function updateUserStatus(id, status) {
  return request.put(`/users/${id}/status`, null, { params: { status } })
}

export function deleteUser(id) {
  return request.delete(`/users/${id}`)
}

export function getUserPublicProfile(userId) {
  return request.get(`/users/${userId}/public`)
}
