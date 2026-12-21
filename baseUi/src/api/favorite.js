import request from '@/utils/request'

export function getFavoriteStatus(itemId) {
  return request.get(`/favorites/item/${itemId}`)
}

export function toggleFavorite(itemId) {
  return request.post(`/favorites/${itemId}`)
}

export function pageMyFavorites(params) {
  return request.get('/favorites/my', { params })
}
