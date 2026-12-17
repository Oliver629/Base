package com.base.boot.controller;

import com.base.boot.common.Result;
import com.base.boot.dto.CategorySaveRequest;
import com.base.boot.entity.Category;
import com.base.boot.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
@Tag(name = "商品分类", description = "前台公开查启用分类，管理员维护分类")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "查询启用中的分类列表（游客可访问）")
    public Result<List<Category>> listEnabled() {
        return Result.ok(categoryService.listEnabled());
    }

    @GetMapping("/all")
    @PreAuthorize("hasAuthority('system:category:list')")
    @Operation(summary = "查询全部分类（含停用，需 system:category:list）")
    public Result<List<Category>> listAll() {
        return Result.ok(categoryService.listAll());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:category:add')")
    @Operation(summary = "新增分类（需 system:category:add）")
    public Result<Long> create(@Valid @RequestBody CategorySaveRequest request) {
        return Result.ok(categoryService.createCategory(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:category:edit')")
    @Operation(summary = "修改分类（需 system:category:edit）")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody CategorySaveRequest request) {
        return Result.ok(categoryService.updateCategory(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:category:delete')")
    @Operation(summary = "删除分类（需 system:category:delete）")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.ok(categoryService.deleteCategory(id));
    }
}
