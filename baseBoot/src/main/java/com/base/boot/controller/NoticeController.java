package com.base.boot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.base.boot.common.Result;
import com.base.boot.dto.NoticeQuery;
import com.base.boot.entity.Notice;
import com.base.boot.service.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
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

/** 示例 CRUD 模块：接毕设时复制这个控制器 + Service + 实体 + 前端页面即可。 */
@RestController
@RequestMapping("/notices")
@RequiredArgsConstructor
@Tag(name = "示例公告", description = "通用 CRUD 样板")
public class NoticeController {

    private final NoticeService noticeService;

    @GetMapping
    @PreAuthorize("hasAuthority('system:notice:list')")
    @Operation(summary = "分页查询公告")
    public Result<IPage<Notice>> list(@RequestParam(defaultValue = "1") Integer page,
                                      @RequestParam(defaultValue = "10") Integer size,
                                      NoticeQuery query) {
        return Result.ok(noticeService.pageNotices(query,
                new Page<>(Math.max(page, 1), Math.max(size, 1))));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('system:notice:list')")
    @Operation(summary = "公告详情")
    public Result<Notice> detail(@PathVariable Long id) {
        return Result.ok(noticeService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:notice:add')")
    @Operation(summary = "新增公告")
    public Result<Boolean> create(@RequestBody Notice notice) {
        notice.setId(null);
        return Result.ok(noticeService.save(notice));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:notice:edit')")
    @Operation(summary = "编辑公告")
    public Result<Boolean> update(@PathVariable Long id, @RequestBody Notice notice) {
        notice.setId(id);
        return Result.ok(noticeService.updateById(notice));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:notice:delete')")
    @Operation(summary = "删除公告")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.ok(noticeService.removeById(id));
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('system:notice:delete')")
    @Operation(summary = "批量删除公告")
    public Result<Boolean> batchDelete(@RequestParam List<Long> ids) {
        return Result.ok(noticeService.removeByIds(ids));
    }
}
