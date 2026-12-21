package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.entity.Favorite;
import com.base.boot.entity.Item;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.FavoriteMapper;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.service.FavoriteService;
import com.base.boot.service.ItemService;
import com.base.boot.vo.FavoriteStatusVO;
import com.base.boot.vo.ItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl extends ServiceImpl<FavoriteMapper, Favorite> implements FavoriteService {

    private final ItemMapper itemMapper;
    private final UserMapper userMapper;
    private final ItemService itemService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FavoriteStatusVO toggleFavorite(String username, Long itemId) {
        User currentUser = requireUser(username);
        Item item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new BusinessException(404, "商品不存在");
        }

        Favorite existing = getOne(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, currentUser.getId())
                .eq(Favorite::getItemId, itemId));

        boolean favorited;
        if (existing != null) {
            removeById(existing.getId());
            favorited = false;
        } else {
            if (Objects.equals(item.getSellerId(), currentUser.getId())) {
                throw new BusinessException(400, "不能收藏自己发布的商品");
            }
            Favorite fav = new Favorite();
            fav.setUserId(currentUser.getId());
            fav.setItemId(itemId);
            try {
                save(fav);
            } catch (DuplicateKeyException ignored) {
                // 并发双击收藏时忽略唯一键冲突
            }
            favorited = true;
        }

        Long count = countByItemId(itemId);
        return new FavoriteStatusVO(favorited, count);
    }

    @Override
    public FavoriteStatusVO getFavoriteStatus(String usernameOrNull, Long itemId) {
        Long count = countByItemId(itemId);
        boolean favorited = false;
        if (StringUtils.hasText(usernameOrNull)) {
            User currentUser = userMapper.selectByUsername(usernameOrNull);
            if (currentUser != null) {
                favorited = count(Wrappers.<Favorite>lambdaQuery()
                        .eq(Favorite::getUserId, currentUser.getId())
                        .eq(Favorite::getItemId, itemId)) > 0;
            }
        }
        return new FavoriteStatusVO(favorited, count);
    }

    @Override
    public IPage<ItemVO> pageMyFavorites(String username, Page<Favorite> page) {
        User currentUser = requireUser(username);
        IPage<Favorite> favPage = baseMapper.selectPage(page, Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, currentUser.getId())
                .orderByDesc(Favorite::getId));

        Page<ItemVO> voPage = new Page<>(favPage.getCurrent(), favPage.getSize(), favPage.getTotal());
        List<Favorite> favRecords = favPage.getRecords();
        if (favRecords.isEmpty()) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        List<Long> itemIds = favRecords.stream().map(Favorite::getItemId).distinct().toList();
        Map<Long, Item> itemMap = itemMapper.selectBatchIds(itemIds).stream()
                .collect(Collectors.toMap(Item::getId, Function.identity(), (a, b) -> a));
        // 按收藏时间倒序保留原有排列顺序
        List<Item> orderedItems = favRecords.stream()
                .map(fav -> itemMap.get(fav.getItemId()))
                .filter(Objects::nonNull)
                .toList();

        voPage.setRecords(itemService.toVOList(orderedItems));
        return voPage;
    }

    private Long countByItemId(Long itemId) {
        return count(Wrappers.<Favorite>lambdaQuery().eq(Favorite::getItemId, itemId));
    }

    private User requireUser(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return user;
    }
}
