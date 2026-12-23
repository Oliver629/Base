export const WANTED_STATUS_MAP = {
  0: { label: '已关闭', type: 'info' },
  1: { label: '求购中', type: 'success' },
  2: { label: '已求到', type: 'warning' }
}

export function getWantedStatusInfo(status) {
  return WANTED_STATUS_MAP[status] || { label: '未知', type: 'info' }
}

export function formatExpectedPrice(expectedPrice) {
  if (expectedPrice !== null && expectedPrice !== undefined && expectedPrice !== '') {
    return `预期 ¥${Number(expectedPrice).toFixed(2)}`
  }
  return '私聊'
}
