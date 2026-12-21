package com.base.boot.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.CommentCreateRequest;
import com.base.boot.entity.Comment;
import com.base.boot.vo.CommentVO;

import java.util.List;

public interface CommentService extends IService<Comment> {

    List<CommentVO> listByItem(Long itemId);

    CommentVO createComment(String username, CommentCreateRequest request);

    boolean deleteComment(String username, Long id);
}
