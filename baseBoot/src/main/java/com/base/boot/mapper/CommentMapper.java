package com.base.boot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.base.boot.entity.Comment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
}
