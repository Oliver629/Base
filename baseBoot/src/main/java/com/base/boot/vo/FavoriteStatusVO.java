package com.base.boot.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 商品收藏状态与收藏人数视图对象。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteStatusVO {

    private Boolean favorited;
    private Long count;
}
