package com.base.boot.controller;

import com.base.boot.common.Result;
import com.base.boot.dto.CommentCreateRequest;
import com.base.boot.service.CommentService;
import com.base.boot.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
@Tag(name = "商品留言咨询", description = "商品详情页问答留言与回复")
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/item/{itemId}")
    @Operation(summary = "查询某商品的留言列表（游客可访问，二级树形结构）")
    public Result<List<CommentVO>> listByItem(@PathVariable Long itemId) {
        return Result.ok(commentService.listByItem(itemId));
    }

    @PostMapping
    @Operation(summary = "发表留言或回复（需登录）")
    public Result<CommentVO> create(@AuthenticationPrincipal UserDetails userDetails,
                                    @Valid @RequestBody CommentCreateRequest request) {
        return Result.ok(commentService.createComment(userDetails.getUsername(), request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除留言（仅留言本人、卖家或管理员）")
    public Result<Boolean> delete(@AuthenticationPrincipal UserDetails userDetails,
                                  @PathVariable Long id) {
        return Result.ok(commentService.deleteComment(userDetails.getUsername(), id));
    }
}
