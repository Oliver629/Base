package com.base.boot.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 创建二手交易订单请求。 */
@Data
public class OrderCreateRequest {

    @NotNull(message = "商品 id 不能为空")
    private Long itemId;

    @Size(max = 64, message = "联系人不能超过 64 个字符")
    private String contactName;

    @Size(max = 32, message = "联系电话不能超过 32 个字符")
    private String contactPhone;

    @Size(max = 255, message = "订单备注不能超过 255 个字符")
    private String remark;
}
