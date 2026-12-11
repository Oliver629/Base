import request from '@/utils/request'

export function pageNotices(params) {
  return request.get('/notices', { params })
}

export function getNotice(id) {
  return request.get(`/notices/${id}`)
}

export function createNotice(data) {
  return request.post('/notices', data)
}

export function updateNotice(id, data) {
  return request.put(`/notices/${id}`, data)
}

export function deleteNotice(id) {
  return request.delete(`/notices/${id}`)
}

export function batchDeleteNotices(ids) {
  return request.delete('/notices/batch', { params: { ids: ids.join(',') } })
}
