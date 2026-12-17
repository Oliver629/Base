package com.base.boot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.base.boot.entity.Category;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
}
