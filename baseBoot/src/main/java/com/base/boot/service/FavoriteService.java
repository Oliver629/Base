package com.base.boot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.entity.Favorite;
import com.base.boot.vo.FavoriteStatusVO;
import com.base.boot.vo.ItemVO;

public interface FavoriteService extends IService<Favorite> {

    FavoriteStatusVO toggleFavorite(String username, Long itemId);

    FavoriteStatusVO getFavoriteStatus(String usernameOrNull, Long itemId);

    IPage<ItemVO> pageMyFavorites(String username, Page<Favorite> page);
}
