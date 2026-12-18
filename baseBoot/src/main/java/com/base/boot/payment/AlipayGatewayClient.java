package com.base.boot.payment;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.AlipayResponse;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.domain.AlipayTradeCloseModel;
import com.alipay.api.domain.AlipayTradePagePayModel;
import com.alipay.api.domain.AlipayTradeQueryModel;
import com.alipay.api.domain.AlipayTradeRefundModel;
import com.alipay.api.domain.AlipayTradeWapPayModel;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradeCloseRequest;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.request.AlipayTradeWapPayRequest;
import com.alipay.api.response.AlipayTradeCloseResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.alipay.api.response.AlipayTradeRefundResponse;
import com.base.boot.config.AlipayProperties;
import com.base.boot.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * 支付宝开放平台网关客户端封装。
 * 负责电脑网站支付、手机网站支付、查单、关单、退款与回调验签。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlipayGatewayClient {

    private final AlipayProperties props;

    /** 创建电脑网站支付自动提交表单（PC 浏览器跳转支付宝收银台）。 */
    public String createPagePayForm(String outTradeNo, BigDecimal amount, String subject) {
        AlipayClient client = buildClient();
        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        request.setNotifyUrl(props.getNotifyUrl());
        request.setReturnUrl(props.getReturnUrl());

        AlipayTradePagePayModel model = new AlipayTradePagePayModel();
        model.setOutTradeNo(outTradeNo);
        model.setTotalAmount(formatAmount(amount));
        model.setSubject(subject);
        model.setProductCode("FAST_INSTANT_TRADE_PAY");
        request.setBizModel(model);

        try {
            return client.pageExecute(request).getBody();
        } catch (AlipayApiException e) {
            log.error("生成支付宝电脑网站支付表单失败 outTradeNo={}", outTradeNo, e);
            throw new BusinessException(500, "调用支付宝收银台失败：" + e.getErrMsg());
        }
    }

    /** 创建手机网站支付自动提交表单（H5 浏览器跳转支付宝收银台）。 */
    public String createWapPayForm(String outTradeNo, BigDecimal amount, String subject) {
        AlipayClient client = buildClient();
        AlipayTradeWapPayRequest request = new AlipayTradeWapPayRequest();
        request.setNotifyUrl(props.getNotifyUrl());
        request.setReturnUrl(props.getReturnUrl());

        AlipayTradeWapPayModel model = new AlipayTradeWapPayModel();
        model.setOutTradeNo(outTradeNo);
        model.setTotalAmount(formatAmount(amount));
        model.setSubject(subject);
        model.setProductCode("QUICK_WAP_WAY");
        request.setBizModel(model);

        try {
            return client.pageExecute(request).getBody();
        } catch (AlipayApiException e) {
            log.error("生成支付宝手机网站支付表单失败 outTradeNo={}", outTradeNo, e);
            throw new BusinessException(500, "调用支付宝手机收银台失败：" + e.getErrMsg());
        }
    }

    /** 主动查询支付交易状态（用户尚未扫码/登录收银台时返回 ACQ.TRADE_NOT_EXIST，视为未支付）。 */
    public AlipayTradeQueryResponse queryTrade(String outTradeNo) {
        AlipayClient client = buildClient();
        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        AlipayTradeQueryModel model = new AlipayTradeQueryModel();
        model.setOutTradeNo(outTradeNo);
        request.setBizModel(model);
        try {
            return client.execute(request);
        } catch (AlipayApiException e) {
            log.warn("查询支付宝交易异常 outTradeNo={}", outTradeNo, e);
            return null;
        }
    }

    /** 关闭未支付的支付宝交易单（超时关单/取消订单时尽力调用，若未在支付宝落单则忽略）。 */
    public void closeTradeQuietly(String outTradeNo) {
        if (!props.isConfigured() || !StringUtils.hasText(outTradeNo)) {
            return;
        }
        try {
            AlipayTradeCloseRequest request = new AlipayTradeCloseRequest();
            AlipayTradeCloseModel model = new AlipayTradeCloseModel();
            model.setOutTradeNo(outTradeNo);
            request.setBizModel(model);
            AlipayTradeCloseResponse resp = buildClient().execute(request);
            log.debug("关闭支付宝交易 outTradeNo={} subCode={}", outTradeNo, resp.getSubCode());
        } catch (Exception e) {
            log.debug("关闭支付宝未支付交易忽略异常 outTradeNo={}: {}", outTradeNo, e.getMessage());
        }
    }

    /** 订单退款（支持幂等请求号 outRequestNo）。 */
    public AlipayTradeRefundResponse refundTrade(String payOutTradeNo,
                                                 String payTradeNo,
                                                 String refundOutRequestNo,
                                                 BigDecimal refundAmount,
                                                 String reason) {
        AlipayClient client = buildClient();
        AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
        AlipayTradeRefundModel model = new AlipayTradeRefundModel();
        model.setOutTradeNo(payOutTradeNo);
        if (StringUtils.hasText(payTradeNo)) {
            model.setTradeNo(payTradeNo);
        }
        model.setOutRequestNo(refundOutRequestNo);
        model.setRefundAmount(formatAmount(refundAmount));
        model.setRefundReason(reason);
        request.setBizModel(model);

        try {
            AlipayTradeRefundResponse response = client.execute(request);
            if (!response.isSuccess()) {
                throw new BusinessException(500, "支付宝退款失败：" + extractError(response));
            }
            return response;
        } catch (AlipayApiException e) {
            log.error("支付宝退款异常 payOutTradeNo={}", payOutTradeNo, e);
            throw new BusinessException(500, "调用支付宝退款接口异常：" + e.getErrMsg());
        }
    }

    /** 校验支付宝同步/异步回调 RSA2 签名。 */
    public boolean verifySignature(Map<String, String> params) {
        if (!props.isConfigured()) {
            return false;
        }
        try {
            return AlipaySignature.rsaCheckV1(
                    params,
                    props.getAlipayPublicKey(),
                    props.getCharset(),
                    props.getSignType());
        } catch (AlipayApiException e) {
            log.error("支付宝回调验签异常", e);
            return false;
        }
    }

    private AlipayClient buildClient() {
        if (!props.isConfigured()) {
            throw new BusinessException(500,
                    "支付宝沙箱尚未配置密钥，请按 docs/支付宝沙箱配置指南.md 设置 ALIPAY_APP_ID / ALIPAY_PRIVATE_KEY / ALIPAY_PUBLIC_KEY");
        }
        return new DefaultAlipayClient(
                props.getGateway(),
                props.getAppId(),
                props.getPrivateKey(),
                props.getFormat(),
                props.getCharset(),
                props.getAlipayPublicKey(),
                props.getSignType());
    }

    private String formatAmount(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String extractError(AlipayResponse response) {
        if (StringUtils.hasText(response.getSubMsg())) {
            return response.getSubMsg() + " (" + response.getSubCode() + ")";
        }
        return response.getMsg() + " (" + response.getCode() + ")";
    }
}
