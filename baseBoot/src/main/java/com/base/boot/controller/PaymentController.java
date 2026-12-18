package com.base.boot.controller;

import com.base.boot.common.Result;
import com.base.boot.service.PaymentService;
import com.base.boot.vo.OrderVO;
import com.base.boot.vo.PayInitiateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/pay/alipay")
@RequiredArgsConstructor
@Tag(name = "支付宝支付", description = "沙箱网页/H5收银台、异步回调验签与主动查单同步")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/pay/{orderNo}")
    @Operation(summary = "发起支付宝支付（返回自动跳转收银台的 formHtml）")
    public Result<PayInitiateVO> pay(@AuthenticationPrincipal UserDetails userDetails,
                                     @PathVariable String orderNo,
                                     @RequestParam(defaultValue = "PAGE") String channel) {
        return Result.ok(paymentService.initiateAlipay(userDetails.getUsername(), orderNo, channel));
    }

    @PostMapping("/sync/{orderNo}")
    @Operation(summary = "主动向支付宝网关查询并同步订单支付状态")
    public Result<OrderVO> sync(@AuthenticationPrincipal UserDetails userDetails,
                                @PathVariable String orderNo) {
        return Result.ok(paymentService.syncOrderPaymentStatus(userDetails.getUsername(), orderNo));
    }

    /** 支付宝服务器异步回调：必须返回纯文本 "success" 或 "failure"，不能包装成 Result JSON。 */
    @PostMapping(value = "/notify", produces = MediaType.TEXT_PLAIN_VALUE)
    @Operation(summary = "支付宝异步通知回调（免登录，由支付宝服务器调用）")
    public String alipayNotify(HttpServletRequest request) {
        return paymentService.handleAlipayNotify(extractRequestParams(request));
    }

    /** 浏览器在支付宝收银台付款完成后同步跳回此地址，后端查单同步后 302 跳回前端支付结果页。 */
    @GetMapping("/return")
    @Operation(summary = "支付宝同步跳转回调（免登录，302 重定向回前端结果页）")
    public void alipayReturn(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String redirectUrl = paymentService.handleAlipayReturn(extractRequestParams(request));
        response.sendRedirect(redirectUrl);
    }

    private Map<String, String> extractRequestParams(HttpServletRequest request) {
        Map<String, String> result = new HashMap<>();
        Map<String, String[]> parameterMap = request.getParameterMap();
        for (Map.Entry<String, String[]> entry : parameterMap.entrySet()) {
            String[] values = entry.getValue();
            if (values != null && values.length > 0) {
                result.put(entry.getKey(), String.join(",", values));
            }
        }
        return result;
    }
}
