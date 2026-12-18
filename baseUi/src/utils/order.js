export const ORDER_STATUS_OPTIONS = [
  { value: 0, label: '待支付' },
  { value: 1, label: '待交付' },
  { value: 2, label: '待收货' },
  { value: 4, label: '已完成' },
  { value: 5, label: '已取消' }
]

export function getOrderStatusInfo(status) {
  const map = {
    0: { label: '待支付', type: 'warning' },
    1: { label: '待交付', type: 'primary' },
    2: { label: '待收货', type: 'info' },
    4: { label: '已完成', type: 'success' },
    5: { label: '已取消', type: 'info' }
  }
  return map[status] || { label: '未知状态', type: 'info' }
}

export function getPayStatusInfo(payStatus) {
  const map = {
    0: { label: '未支付', type: 'warning' },
    1: { label: '已支付', type: 'success' },
    2: { label: '已全额退款', type: 'info' }
  }
  return map[payStatus] || { label: '未知', type: 'info' }
}

export function formatMoney(value) {
  return Number(value || 0).toFixed(2)
}

/** 计算距离 expireTime 的剩余文本，如 "14分32秒" 或 "已超时" */
export function formatExpireCountdown(expireTime, nowMs = Date.now()) {
  if (!expireTime) return ''
  const target = new Date(String(expireTime).replace(/-/g, '/')).getTime()
  if (Number.isNaN(target)) return ''
  const diff = Math.floor((target - nowMs) / 1000)
  if (diff <= 0) return '已超时'
  const minutes = Math.floor(diff / 60)
  const seconds = diff % 60
  return `${minutes}分${String(seconds).padStart(2, '0')}秒`
}
