package com.base.boot.dto;

import lombok.Data;

/** 用户列表查询条件。新增查询条件时在这里加字段，service 里加一行 wrapper 即可。 */
@Data
public class UserQuery {

    private String username;
    private String nickname;
    private Integer status;
}
