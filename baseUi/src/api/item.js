import request from '@/utils/request'

export function pagePublicItems(params) {
  return request.get('/items', { params })
}

export function getItemDetail(id) {
  return request.get(`/items/${id}`)
}

export function pageMyItems(params) {
  return request.get('/items/my', { params })
}

export function pageAdminItems(params) {
  return request.get('/items/admin', { params })
}

export function createItem(data) {
  return request.post('/items', data)
}

export function updateItem(id, data) {
  return request.put(`/items/${id}`, data)
}

export function updateItemStatus(id, status) {
  return request.put(`/items/${id}/status`, null, { params: { status } })
}

export function deleteItem(id) {
  return request.delete(`/items/${id}`)
}
