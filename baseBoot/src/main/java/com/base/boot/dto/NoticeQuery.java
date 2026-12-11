package com.base.boot.dto;

import lombok.Data;

/** 公告列表查询条件。 */
@Data
public class NoticeQuery {

    private String title;
    private Integer type;
    private Integer status;
}
