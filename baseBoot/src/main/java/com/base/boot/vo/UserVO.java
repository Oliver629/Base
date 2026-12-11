package com.base.boot.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 返回给前端的用户视图对象，天然不含 password。 */
@Data
public class UserVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String email;
    private String phone;
    private Integer status;
    private LocalDateTime createTime;
    private List<String> roles;
}
