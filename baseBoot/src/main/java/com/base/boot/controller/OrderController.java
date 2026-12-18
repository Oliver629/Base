package com.base.boot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.common.Result;
import com.base.boot.dto.OrderCancelRequest;
import com.base.boot.dto.OrderCreateRequest;
import com.base.boot.dto.OrderQuery;
import com.base.boot.service.OrderService;
import com.base.boot.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Tag(name = "二手交易订单", description = "下单锁库存、买卖家订单列表、交付与确认收货")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "创建二手购买订单")
    public Result<OrderVO> create(@AuthenticationPrincipal UserDetails userDetails,
                                  @Valid @RequestBody OrderCreateRequest request) {
        return Result.ok(orderService.createOrder(userDetails.getUsername(), request));
    }

    @GetMapping("/bought")
    @Operation(summary = "我买到的订单分页")
    public Result<IPage<OrderVO>> bought(@AuthenticationPrincipal UserDetails userDetails,
                                         @RequestParam(defaultValue = "1") Integer page,
                                         @RequestParam(defaultValue = "10") Integer size,
                                         OrderQuery query) {
        return Result.ok(orderService.pageBoughtOrders(userDetails.getUsername(), query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/sold")
    @Operation(summary = "我卖出的订单分页")
    public Result<IPage<OrderVO>> sold(@AuthenticationPrincipal UserDetails userDetails,
                                       @RequestParam(defaultValue = "1") Integer page,
                                       @RequestParam(defaultValue = "10") Integer size,
                                       OrderQuery query) {
        return Result.ok(orderService.pageSoldOrders(userDetails.getUsername(), query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "全平台订单分页（仅管理员）")
    public Result<IPage<OrderVO>> adminList(@RequestParam(defaultValue = "1") Integer page,
                                            @RequestParam(defaultValue = "10") Integer size,
                                            OrderQuery query) {
        return Result.ok(orderService.pageAdminOrders(query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/{orderNo}")
    @Operation(summary = "订单详情（仅买家、卖家或管理员）")
    public Result<OrderVO> detail(@AuthenticationPrincipal UserDetails userDetails,
                                  @PathVariable String orderNo) {
        return Result.ok(orderService.getDetail(userDetails.getUsername(), orderNo));
    }

    @PostMapping("/{orderNo}/cancel")
    @Operation(summary = "取消订单（已付款自动原路退款）")
    public Result<OrderVO> cancel(@AuthenticationPrincipal UserDetails userDetails,
                                  @PathVariable String orderNo,
                                  @Valid @RequestBody(required = false) OrderCancelRequest request) {
        String reason = request != null ? request.getReason() : null;
        return Result.ok(orderService.cancelOrder(userDetails.getUsername(), orderNo, reason));
    }

    @PostMapping("/{orderNo}/deliver")
    @Operation(summary = "卖家确认交付/发货")
    public Result<OrderVO> deliver(@AuthenticationPrincipal UserDetails userDetails,
                                   @PathVariable String orderNo) {
        return Result.ok(orderService.deliverOrder(userDetails.getUsername(), orderNo));
    }

    @PostMapping("/{orderNo}/confirm-receive")
    @Operation(summary = "买家确认收货完结订单")
    public Result<OrderVO> confirmReceive(@AuthenticationPrincipal UserDetails userDetails,
                                          @PathVariable String orderNo) {
        return Result.ok(orderService.confirmReceive(userDetails.getUsername(), orderNo));
    }
}
