package com.base.boot.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** 取消订单请求。 */
@Data
public class OrderCancelRequest {

    @Size(max = 255, message = "取消原因不能超过 255 个字符")
    private String reason;
}
