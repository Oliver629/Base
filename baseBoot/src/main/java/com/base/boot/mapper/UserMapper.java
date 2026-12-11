package com.base.boot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.base.boot.entity.Menu;
import com.base.boot.entity.Role;
import com.base.boot.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT * FROM sys_user WHERE username = #{username} AND deleted = 0")
    User selectByUsername(@Param("username") String username);

    @Select("""
            SELECT r.* FROM sys_role r
            JOIN sys_user_role ur ON r.id = ur.role_id
            JOIN sys_user u ON u.id = ur.user_id
            WHERE u.id = #{userId} AND r.deleted = 0
            """)
    List<Role> selectRolesByUserId(@Param("userId") Long userId);

    @Select("""
            SELECT DISTINCT m.* FROM sys_menu m
            JOIN sys_role_menu rm ON m.id = rm.menu_id
            JOIN sys_user_role ur ON ur.role_id = rm.role_id
            WHERE ur.user_id = #{userId} AND m.deleted = 0 AND m.visible = 1
            ORDER BY m.sort
            """)
    List<Menu> selectMenusByUserId(@Param("userId") Long userId);

    @Select("""
            SELECT DISTINCT m.permission FROM sys_menu m
            JOIN sys_role_menu rm ON m.id = rm.menu_id
            JOIN sys_user_role ur ON ur.role_id = rm.role_id
            WHERE ur.user_id = #{userId} AND m.deleted = 0
              AND m.permission IS NOT NULL AND m.permission <> ''
            """)
    List<String> selectPermissionsByUserId(@Param("userId") Long userId);
}
