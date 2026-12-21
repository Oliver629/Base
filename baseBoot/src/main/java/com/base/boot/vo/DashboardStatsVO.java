package com.base.boot.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** 管理员后台统计看板数据。 */
@Data
public class DashboardStatsVO {

    private Long userCount;
    private Long onSaleItemCount;
    private Long totalItemCount;
    private Long totalOrderCount;
    private Long paidOrderCount;
    private Long completedOrderCount;
    private BigDecimal totalGmv;

    private List<CategoryStatVO> categoryStats;
    private List<StatusStatVO> orderStatusStats;
    private List<DailyTrendVO> dailyTrends;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryStatVO {
        private Long categoryId;
        private String categoryName;
        private Long itemCount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusStatVO {
        private Integer status;
        private String label;
        private Long count;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyTrendVO {
        private String date;
        private Long orderCount;
        private BigDecimal amount;
    }
}
