package com.base.boot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.base.boot.entity.Wanted;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface WantedMapper extends BaseMapper<Wanted> {

    @Update("UPDATE biz_wanted SET view_count = view_count + 1 WHERE id = #{id} AND deleted = 0")
    int incrementViewCount(@Param("id") Long id);
}
