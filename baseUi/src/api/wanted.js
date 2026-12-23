import request from '@/utils/request'

export function pageWanted(params) {
  return request.get('/wanted', { params })
}

export function pageMyWanted(params) {
  return request.get('/wanted/my', { params })
}

export function pageAdminWanted(params) {
  return request.get('/wanted/admin', { params })
}

export function getWantedDetail(id) {
  return request.get(`/wanted/${id}`)
}

export function createWanted(data) {
  return request.post('/wanted', data)
}

export function updateWanted(id, data) {
  return request.put(`/wanted/${id}`, data)
}

export function updateWantedStatus(id, status) {
  return request.put(`/wanted/${id}/status`, null, { params: { status } })
}

export function deleteWanted(id) {
  return request.delete(`/wanted/${id}`)
}

export function listWantedOffers(id) {
  return request.get(`/wanted/${id}/offers`)
}

export function createWantedOffer(data) {
  return request.post('/wanted/offers', data)
}

export function deleteWantedOffer(offerId) {
  return request.delete(`/wanted/offers/${offerId}`)
}
