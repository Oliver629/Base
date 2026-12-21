package com.base.boot.controller;

import com.base.boot.common.Result;
import com.base.boot.service.DashboardService;
import com.base.boot.vo.DashboardStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@Tag(name = "管理后台统计看板", description = "平台核心指标、分类商品分布与近 7 天交易趋势")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "获取管理后台统计数据（仅管理员）")
    public Result<DashboardStatsVO> stats() {
        return Result.ok(dashboardService.getAdminStats());
    }
}
