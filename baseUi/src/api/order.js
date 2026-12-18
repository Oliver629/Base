import request from '@/utils/request'

/** 创建订单 */
export function createOrder(data) {
  return request({ url: '/orders', method: 'post', data })
}

/** 我买到的订单分页 */
export function getBoughtOrders(params) {
  return request({ url: '/orders/bought', method: 'get', params })
}

/** 我卖出的订单分页 */
export function getSoldOrders(params) {
  return request({ url: '/orders/sold', method: 'get', params })
}

/** 管理员查询全平台订单分页 */
export function getAdminOrders(params) {
  return request({ url: '/orders/admin', method: 'get', params })
}

/** 订单详情 */
export function getOrderDetail(orderNo) {
  return request({ url: `/orders/${orderNo}`, method: 'get' })
}

/** 取消订单（已付款自动原路退款） */
export function cancelOrder(orderNo, data = {}) {
  return request({ url: `/orders/${orderNo}/cancel`, method: 'post', data })
}

/** 卖家确认交付 / 发货 */
export function deliverOrder(orderNo) {
  return request({ url: `/orders/${orderNo}/deliver`, method: 'post' })
}

/** 买家确认收货完结订单 */
export function confirmReceiveOrder(orderNo) {
  return request({ url: `/orders/${orderNo}/confirm-receive`, method: 'post' })
}
