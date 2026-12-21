package com.base.boot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.base.boot.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {
}
