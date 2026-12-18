package com.base.boot.service;

import com.base.boot.vo.OrderVO;
import com.base.boot.vo.PayInitiateVO;

import java.util.Map;

public interface PaymentService {

    /** 发起支付宝在线支付（channel: PAGE=电脑网站 WAP=手机网站）。 */
    PayInitiateVO initiateAlipay(String username, String orderNo, String channel);

    /** 主动向支付宝网关查询并同步订单支付状态（本地无内网穿透也可闭环联调）。 */
    OrderVO syncOrderPaymentStatus(String username, String orderNo);

    /** 处理支付宝异步通知回调，返回 "success" 或 "failure"。 */
    String handleAlipayNotify(Map<String, String> params);

    /** 处理支付宝浏览器同步跳回，同步订单状态后返回应跳转的前端 URL。 */
    String handleAlipayReturn(Map<String, String> params);
}
