package com.base.boot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.common.Result;
import com.base.boot.dto.WantedOfferCreateRequest;
import com.base.boot.dto.WantedQuery;
import com.base.boot.dto.WantedSaveRequest;
import com.base.boot.service.WantedService;
import com.base.boot.vo.WantedOfferVO;
import com.base.boot.vo.WantedVO;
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

import java.util.List;

@RestController
@RequestMapping("/wanted")
@RequiredArgsConstructor
@Tag(name = "求购广场", description = "求购帖发布与管理、卖家报价响应与商品撮合")
public class WantedController {

    private final WantedService wantedService;

    @GetMapping
    @Operation(summary = "分页查询求购广场（游客可访问，默认查求购中）")
    public Result<IPage<WantedVO>> list(@RequestParam(defaultValue = "1") Integer page,
                                        @RequestParam(defaultValue = "10") Integer size,
                                        WantedQuery query) {
        return Result.ok(wantedService.pagePublic(query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/my")
    @Operation(summary = "分页查询我发布的求购（需登录）")
    public Result<IPage<WantedVO>> myWanted(@AuthenticationPrincipal UserDetails userDetails,
                                            @RequestParam(defaultValue = "1") Integer page,
                                            @RequestParam(defaultValue = "10") Integer size,
                                            WantedQuery query) {
        return Result.ok(wantedService.pageMy(userDetails.getUsername(), query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "管理员分页查询全平台求购（含已关闭）")
    public Result<IPage<WantedVO>> adminWanted(@RequestParam(defaultValue = "1") Integer page,
                                               @RequestParam(defaultValue = "10") Integer size,
                                               WantedQuery query) {
        return Result.ok(wantedService.pageAdmin(query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "求购帖详情（游客可访问，自动增加浏览量）")
    public Result<WantedVO> detail(@PathVariable Long id,
                                   @AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return Result.ok(wantedService.getDetail(id, username));
    }

    @PostMapping
    @Operation(summary = "发布求购需求（需登录）")
    public Result<Long> create(@AuthenticationPrincipal UserDetails userDetails,
                               @Valid @RequestBody WantedSaveRequest request) {
        return Result.ok(wantedService.createWanted(userDetails.getUsername(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑求购需求（仅本人或管理员）")
    public Result<Boolean> update(@AuthenticationPrincipal UserDetails userDetails,
                                  @PathVariable Long id,
                                  @Valid @RequestBody WantedSaveRequest request) {
        return Result.ok(wantedService.updateWanted(userDetails.getUsername(), id, request));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "修改求购状态：0=关闭 1=求购中 2=已求到（仅本人或管理员）")
    public Result<Boolean> updateStatus(@AuthenticationPrincipal UserDetails userDetails,
                                        @PathVariable Long id,
                                        @RequestParam Integer status) {
        return Result.ok(wantedService.updateStatus(userDetails.getUsername(), id, status));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除求购帖（仅本人或管理员）")
    public Result<Boolean> delete(@AuthenticationPrincipal UserDetails userDetails,
                                  @PathVariable Long id) {
        return Result.ok(wantedService.deleteWanted(userDetails.getUsername(), id));
    }

    @GetMapping("/{id}/offers")
    @Operation(summary = "查询求购帖下的卖家报价响应列表（游客可访问）")
    public Result<List<WantedOfferVO>> listOffers(@PathVariable Long id) {
        return Result.ok(wantedService.listOffers(id));
    }

    @PostMapping("/offers")
    @Operation(summary = "卖家报价响应求购（我有货，可选关联自己的在售商品）")
    public Result<WantedOfferVO> createOffer(@AuthenticationPrincipal UserDetails userDetails,
                                             @Valid @RequestBody WantedOfferCreateRequest request) {
        return Result.ok(wantedService.createOffer(userDetails.getUsername(), request));
    }

    @DeleteMapping("/offers/{offerId}")
    @Operation(summary = "删除报价响应（仅报价卖家、求购人或管理员）")
    public Result<Boolean> deleteOffer(@AuthenticationPrincipal UserDetails userDetails,
                                       @PathVariable Long offerId) {
        return Result.ok(wantedService.deleteOffer(userDetails.getUsername(), offerId));
    }
}
