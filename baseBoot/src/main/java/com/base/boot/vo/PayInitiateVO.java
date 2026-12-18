package com.base.boot.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 发起支付宝网页/手机支付返回结果。前端将 formHtml 写入页面或新窗口提交即可自动跳转支付宝沙箱收银台。 */
@Data
public class PayInitiateVO {

    private String orderNo;
    private String outTradeNo;
    /** PAGE=电脑网站收银台 WAP=手机网站收银台 */
    private String channel;
    private BigDecimal payAmount;
    /** 支付宝 SDK 生成的自动提交 HTML 表单 */
    private String formHtml;
}
