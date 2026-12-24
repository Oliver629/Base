import request from '@/utils/request'

export function chatBuyerAi(data) {
  return request.post('/ai/buyer/chat', data, { timeout: 60000 })
}

export function chatSellerAi(data) {
  return request.post('/ai/seller/chat', data, { timeout: 60000 })
}
