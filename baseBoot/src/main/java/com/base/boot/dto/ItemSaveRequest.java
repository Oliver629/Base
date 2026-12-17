package com.base.boot.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 发布或编辑二手/租赁商品请求。不接收 sellerId，防止越权篡改。 */
@Data
public class ItemSaveRequest {

    @NotNull(message = "请选择商品分类")
    private Long categoryId;

    @NotBlank(message = "商品标题不能为空")
    @Size(max = 120, message = "商品标题不能超过 120 个字符")
    private String title;

    @Size(max = 2000, message = "商品描述不能超过 2000 个字符")
    private String description;

    @Size(max = 255, message = "封面图 URL 过长")
    private String coverImage;

    private List<String> images;

    @NotNull(message = "请选择交易类型")
    @Min(value = 1, message = "交易类型只能为 1(二手售卖) 或 2(闲置租赁)")
    @Max(value = 2, message = "交易类型只能为 1(二手售卖) 或 2(闲置租赁)")
    private Integer tradeType;

    @NotNull(message = "请填写价格")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    private BigDecimal price;

    @DecimalMin(value = "0.00", message = "押金不能为负数")
    private BigDecimal deposit;

    @DecimalMin(value = "0.00", message = "原价不能为负数")
    private BigDecimal originalPrice;

    @Size(max = 32, message = "成色描述不能超过 32 个字符")
    private String conditionLevel;

    @Size(max = 128, message = "自提地点不能超过 128 个字符")
    private String location;

    @Min(value = 1, message = "库存数量至少为 1")
    private Integer stock;
}
