import request from '@/utils/request'

export function createReview(data) {
  return request.post('/reviews', data)
}

export function getOrderReview(orderNo) {
  return request.get(`/reviews/order/${orderNo}`)
}

export function getSellerReviewSummary(sellerId, params) {
  return request.get(`/reviews/seller/${sellerId}`, { params })
}

export function getBuyerReviews(buyerId, params) {
  return request.get(`/reviews/buyer/${buyerId}`, { params })
}

export function getBuyerReceivedReviews(buyerId, params) {
  return request.get(`/reviews/buyer-received/${buyerId}`, { params })
}

