package com.base.boot.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 发布或编辑求购需求请求。 */
@Data
public class WantedSaveRequest {

    @NotNull(message = "请选择求购分类")
    private Long categoryId;

    @NotBlank(message = "求购标题不能为空")
    @Size(max = 120, message = "求购标题不能超过 120 个字符")
    private String title;

    @Size(max = 2000, message = "需求描述不能超过 2000 个字符")
    private String description;

    @Size(max = 255, message = "参考图 URL 过长")
    private String referenceImage;

    @DecimalMin(value = "0.01", message = "心理预期价必须大于 0")
    private BigDecimal expectedPrice;

    @Size(max = 128, message = "期望地点不能超过 128 个字符")
    private String location;
}
