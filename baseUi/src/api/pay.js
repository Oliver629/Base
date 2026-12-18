import request from '@/utils/request'

/** 发起支付宝支付（跳转收银台） */
export function initiateAlipayPay(orderNo, channel = 'PAGE') {
  return request({
    url: `/pay/alipay/pay/${orderNo}`,
    method: 'post',
    params: { channel }
  })
}

/** 主动同步订单支付状态 */
export function syncAlipayStatus(orderNo) {
  return request({
    url: `/pay/alipay/sync/${orderNo}`,
    method: 'post'
  })
}

/** 提交支付宝收银台返回的自动跳转表单 */
export function submitAlipayForm(formHtml) {
  const div = document.createElement('div')
  div.style.display = 'none'
  div.innerHTML = formHtml
  document.body.appendChild(div)
  const form = div.querySelector('form')
  if (!form) {
    document.body.removeChild(div)
    throw new Error('支付表单解析失败')
  }
  form.submit()
}
