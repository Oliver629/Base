package com.base.boot.dto;

import lombok.Data;

/** 求购列表查询条件。 */
@Data
public class WantedQuery {

    private String keyword;
    private Long categoryId;
    private Long buyerId;

    /** 0=已关闭 1=求购中 2=已求到 */
    private Integer status;

    /** 排序：latest(默认最新)、price_desc、price_asc、views（兼容 budget_desc/budget_asc） */
    private String sortBy;
}
