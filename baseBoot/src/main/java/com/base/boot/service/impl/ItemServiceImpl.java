package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.dto.ItemQuery;
import com.base.boot.dto.ItemSaveRequest;
import com.base.boot.entity.Category;
import com.base.boot.entity.Item;
import com.base.boot.entity.User;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.CategoryMapper;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.service.ItemService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.base.boot.vo.ItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ItemServiceImpl extends ServiceImpl<ItemMapper, Item> implements ItemService {

    /** 拥有该权限码的用户可以查看/编辑/下架/删除任何人的商品（对应 sys_menu id=40）。 */
    private static final String PERM_ITEM_MANAGE = "biz:item:manage";

    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

    @Override
    public IPage<ItemVO> pagePublicItems(ItemQuery query, Page<Item> page) {
        LambdaQueryWrapper<Item> wrapper = buildQueryWrapper(query);
        wrapper.eq(Item::getStatus, 1);
        return toVOPage(baseMapper.selectPage(page, wrapper));
    }

    @Override
    public IPage<ItemVO> pageMyItems(String username, ItemQuery query, Page<Item> page) {
        User currentUser = requireUser(username);
        LambdaQueryWrapper<Item> wrapper = buildQueryWrapper(query);
        wrapper.eq(Item::getSellerId, currentUser.getId());
        if (query != null && query.getStatus() != null) {
            wrapper.eq(Item::getStatus, query.getStatus());
        }
        return toVOPage(baseMapper.selectPage(page, wrapper));
    }

    @Override
    public IPage<ItemVO> pageAdminItems(ItemQuery query, Page<Item> page) {
        LambdaQueryWrapper<Item> wrapper = buildQueryWrapper(query);
        if (query != null) {
            wrapper.eq(query.getStatus() != null, Item::getStatus, query.getStatus());
        }
        return toVOPage(baseMapper.selectPage(page, wrapper));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ItemVO getDetail(Long id, String currentUsername) {
        Item item = getById(id);
        if (item == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (!Objects.equals(item.getStatus(), 1)) {
            boolean canView = false;
            if (StringUtils.hasText(currentUsername)) {
                User currentUser = userMapper.selectByUsername(currentUsername);
                if (currentUser != null && (Objects.equals(item.getSellerId(), currentUser.getId()) || canManageAllItems(currentUser.getId()))) {
                    canView = true;
                }
            }
            if (!canView) {
                throw new BusinessException(404, "商品已下架或不存在");
            }
        }
        baseMapper.incrementViewCount(id);
        item.setViewCount((item.getViewCount() != null ? item.getViewCount() : 0) + 1);
        return toVOPage(new Page<Item>(1, 1, 1).setRecords(List.of(item))).getRecords().get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createItem(String username, ItemSaveRequest request) {
        User currentUser = requireUser(username);
        validateCategory(request.getCategoryId());

        Item item = new Item();
        applySaveRequest(item, request);
        item.setSellerId(currentUser.getId());
        item.setViewCount(0);
        item.setStatus(1);
        save(item);
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateItem(String username, Long id, ItemSaveRequest request) {
        User currentUser = requireUser(username);
        Item item = requireItemAndOwnerOrAdmin(id, currentUser);
        if (Objects.equals(item.getStatus(), 2)) {
            throw new BusinessException(400, "商品正在交易中，暂不支持编辑");
        }
        if (Objects.equals(item.getStatus(), 3)) {
            throw new BusinessException(400, "商品已售出，不支持修改信息或价格");
        }
        validateCategory(request.getCategoryId());
        applySaveRequest(item, request);
        return updateById(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(String username, Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "状态只能设置为 0(下架) 或 1(上架)");
        }
        User currentUser = requireUser(username);
        Item item = requireItemAndOwnerOrAdmin(id, currentUser);
        if (Objects.equals(item.getStatus(), 2)) {
            throw new BusinessException(400, "商品正在交易中，暂不支持上下架");
        }
        if (Objects.equals(item.getStatus(), 3)) {
            throw new BusinessException(400, "商品已售出，不支持上下架");
        }
        item.setStatus(status);
        return updateById(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteItem(String username, Long id) {
        User currentUser = requireUser(username);
        Item item = requireItemAndOwnerOrAdmin(id, currentUser);
        if (Objects.equals(item.getStatus(), 2)) {
            throw new BusinessException(400, "商品正在交易中，不能删除");
        }
        return removeById(id);
    }

    private LambdaQueryWrapper<Item> buildQueryWrapper(ItemQuery query) {
        LambdaQueryWrapper<Item> wrapper = Wrappers.lambdaQuery();
        if (query != null) {
            if (StringUtils.hasText(query.getKeyword())) {
                String kw = query.getKeyword().trim();
                wrapper.and(w -> w.like(Item::getTitle, kw).or().like(Item::getDescription, kw));
            }
            wrapper.eq(query.getCategoryId() != null, Item::getCategoryId, query.getCategoryId())
                    .eq(query.getSellerId() != null, Item::getSellerId, query.getSellerId())
                    .ge(query.getMinPrice() != null, Item::getPrice, query.getMinPrice())
                    .le(query.getMaxPrice() != null, Item::getPrice, query.getMaxPrice());

            String sortBy = query.getSortBy();
            if ("price_asc".equals(sortBy)) {
                wrapper.orderByAsc(Item::getPrice).orderByDesc(Item::getId);
            } else if ("price_desc".equals(sortBy)) {
                wrapper.orderByDesc(Item::getPrice).orderByDesc(Item::getId);
            } else if ("views".equals(sortBy)) {
                wrapper.orderByDesc(Item::getViewCount).orderByDesc(Item::getId);
            } else {
                wrapper.orderByDesc(Item::getId);
            }
        } else {
            wrapper.orderByDesc(Item::getId);
        }
        return wrapper;
    }

    private void applySaveRequest(Item item, ItemSaveRequest request) {
        item.setCategoryId(request.getCategoryId());
        item.setTitle(request.getTitle().trim());
        item.setDescription(request.getDescription());
        item.setPrice(request.getPrice());
        item.setOriginalPrice(request.getOriginalPrice());
        item.setConditionLevel(StringUtils.hasText(request.getConditionLevel()) ? request.getConditionLevel().trim() : "9成新");
        item.setLocation(request.getLocation());
        item.setStock(request.getStock() != null ? request.getStock() : 1);

        List<String> imageList = request.getImages() != null ? request.getImages() : Collections.emptyList();
        item.setImages(serializeImages(imageList));
        if (StringUtils.hasText(request.getCoverImage())) {
            item.setCoverImage(request.getCoverImage().trim());
        } else if (!imageList.isEmpty()) {
            item.setCoverImage(imageList.get(0));
        } else {
            item.setCoverImage(null);
        }
    }

    private void validateCategory(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null || !Objects.equals(category.getStatus(), 1)) {
            throw new BusinessException(400, "所选商品分类不存在或已停用");
        }
    }

    private User requireUser(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return user;
    }

    private Item requireItemAndOwnerOrAdmin(Long id, User currentUser) {
        Item item = getById(id);
        if (item == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (!Objects.equals(item.getSellerId(), currentUser.getId()) && !canManageAllItems(currentUser.getId())) {
            throw new BusinessException(403, "无权操作他人发布的商品");
        }
        return item;
    }

    /** 数据权限中的“管理员例外”也按权限码判断，而不是写死角色名。 */
    private boolean canManageAllItems(Long userId) {
        return userMapper.selectPermissionsByUserId(userId).contains(PERM_ITEM_MANAGE);
    }

    private IPage<ItemVO> toVOPage(IPage<Item> itemPage) {
        Page<ItemVO> voPage = new Page<>(itemPage.getCurrent(), itemPage.getSize(), itemPage.getTotal());
        voPage.setRecords(toVOList(itemPage.getRecords()));
        return voPage;
    }

    @Override
    public List<ItemVO> toVOList(List<Item> records) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> categoryIds = records.stream().map(Item::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Category> categoryMap = categoryIds.isEmpty() ? Collections.emptyMap() :
                categoryMapper.selectBatchIds(categoryIds).stream()
                        .collect(Collectors.toMap(Category::getId, Function.identity(), (a, b) -> a));

        Set<Long> sellerIds = records.stream().map(Item::getSellerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = sellerIds.isEmpty() ? Collections.emptyMap() :
                userMapper.selectBatchIds(sellerIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        return records.stream().map(item -> {
            ItemVO vo = new ItemVO();
            BeanUtils.copyProperties(item, vo);
            vo.setImages(deserializeImages(item.getImages()));
            Category cat = categoryMap.get(item.getCategoryId());
            if (cat != null) {
                vo.setCategoryName(cat.getName());
            }
            User seller = userMap.get(item.getSellerId());
            if (seller != null) {
                vo.setSellerNickname(StringUtils.hasText(seller.getNickname()) ? seller.getNickname() : seller.getUsername());
                vo.setSellerAvatar(seller.getAvatar());
            }
            return vo;
        }).toList();
    }

    private String serializeImages(List<String> images) {
        try {
            return objectMapper.writeValueAsString(images);
        } catch (Exception e) {
            log.warn("序列化商品图片列表失败", e);
            return "[]";
        }
    }

    private List<String> deserializeImages(String imagesJson) {
        if (!StringUtils.hasText(imagesJson)) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(imagesJson, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("反序列化商品图片列表失败: {}", imagesJson);
            return Collections.emptyList();
        }
    }
}
