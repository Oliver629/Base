package com.base.boot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.common.Result;
import com.base.boot.service.FavoriteService;
import com.base.boot.vo.FavoriteStatusVO;
import com.base.boot.vo.ItemVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/favorites")
@RequiredArgsConstructor
@Tag(name = "商品收藏", description = "收藏/取消收藏、商品收藏状态与我的收藏列表")
public class FavoriteController {

    private final FavoriteService favoriteService;

    @PostMapping("/{itemId}")
    @Operation(summary = "收藏或取消收藏商品（需登录，自动切换状态）")
    public Result<FavoriteStatusVO> toggle(@AuthenticationPrincipal UserDetails userDetails,
                                           @PathVariable Long itemId) {
        return Result.ok(favoriteService.toggleFavorite(userDetails.getUsername(), itemId));
    }

    @GetMapping("/item/{itemId}")
    @Operation(summary = "查询商品收藏数与当前用户是否已收藏（游客可访问）")
    public Result<FavoriteStatusVO> status(@PathVariable Long itemId,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return Result.ok(favoriteService.getFavoriteStatus(username, itemId));
    }

    @GetMapping("/my")
    @Operation(summary = "分页查询我的收藏商品（需登录）")
    public Result<IPage<ItemVO>> myFavorites(@AuthenticationPrincipal UserDetails userDetails,
                                             @RequestParam(defaultValue = "1") Integer page,
                                             @RequestParam(defaultValue = "10") Integer size) {
        return Result.ok(favoriteService.pageMyFavorites(userDetails.getUsername(),
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }
}
