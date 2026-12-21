package com.base.boot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.common.Result;
import com.base.boot.dto.ItemQuery;
import com.base.boot.dto.ItemSaveRequest;
import com.base.boot.service.ItemService;
import com.base.boot.vo.ItemVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/items")
@RequiredArgsConstructor
@Tag(name = "二手闲置商品", description = "公开逛商品 + 登录后发布与管理")
public class ItemController {

    private final ItemService itemService;

    @GetMapping
    @Operation(summary = "分页查询在售商品（游客可访问）")
    public Result<IPage<ItemVO>> list(@RequestParam(defaultValue = "1") Integer page,
                                      @RequestParam(defaultValue = "10") Integer size,
                                      ItemQuery query) {
        return Result.ok(itemService.pagePublicItems(query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/my")
    @Operation(summary = "分页查询我发布的商品（需登录）")
    public Result<IPage<ItemVO>> myItems(@AuthenticationPrincipal UserDetails userDetails,
                                         @RequestParam(defaultValue = "1") Integer page,
                                         @RequestParam(defaultValue = "10") Integer size,
                                         ItemQuery query) {
        return Result.ok(itemService.pageMyItems(userDetails.getUsername(), query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "管理员分页查询全平台商品（含下架/交易中/已售出）")
    public Result<IPage<ItemVO>> adminItems(@RequestParam(defaultValue = "1") Integer page,
                                            @RequestParam(defaultValue = "10") Integer size,
                                            ItemQuery query) {
        return Result.ok(itemService.pageAdminItems(query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "商品详情（游客可访问，自动增加浏览量）")
    public Result<ItemVO> detail(@PathVariable Long id,
                                 @AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return Result.ok(itemService.getDetail(id, username));
    }

    @PostMapping
    @Operation(summary = "发布二手闲置商品（需登录）")
    public Result<Long> create(@AuthenticationPrincipal UserDetails userDetails,
                               @Valid @RequestBody ItemSaveRequest request) {
        return Result.ok(itemService.createItem(userDetails.getUsername(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑商品（仅本人或管理员）")
    public Result<Boolean> update(@AuthenticationPrincipal UserDetails userDetails,
                                  @PathVariable Long id,
                                  @Valid @RequestBody ItemSaveRequest request) {
        return Result.ok(itemService.updateItem(userDetails.getUsername(), id, request));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "上架/下架商品：status=1上架 0下架（仅本人或管理员）")
    public Result<Boolean> updateStatus(@AuthenticationPrincipal UserDetails userDetails,
                                        @PathVariable Long id,
                                        @RequestParam Integer status) {
        return Result.ok(itemService.updateStatus(userDetails.getUsername(), id, status));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除商品（仅本人或管理员）")
    public Result<Boolean> delete(@AuthenticationPrincipal UserDetails userDetails,
                                  @PathVariable Long id) {
        return Result.ok(itemService.deleteItem(userDetails.getUsername(), id));
    }
}
