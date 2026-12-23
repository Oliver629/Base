package com.base.boot.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 卖家响应求购（我有货/报价）请求。 */
@Data
public class WantedOfferCreateRequest {

    @NotNull(message = "求购帖 id 不能为空")
    private Long wantedId;

    /** 可选：关联自己已上架的在售商品 id，方便求购人直接点击下单 */
    private Long itemId;

    @NotNull(message = "请填写报价金额")
    @DecimalMin(value = "0.01", message = "报价金额必须大于 0")
    private BigDecimal offerPrice;

    @NotBlank(message = "请填写报价说明")
    @Size(max = 500, message = "报价说明不能超过 500 个字符")
    private String message;
}
