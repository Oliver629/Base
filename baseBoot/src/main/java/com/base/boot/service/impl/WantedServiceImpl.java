package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.dto.WantedOfferCreateRequest;
import com.base.boot.dto.WantedQuery;
import com.base.boot.dto.WantedSaveRequest;
import com.base.boot.entity.Category;
import com.base.boot.entity.Item;
import com.base.boot.entity.User;
import com.base.boot.entity.Wanted;
import com.base.boot.entity.WantedOffer;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.CategoryMapper;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.mapper.WantedMapper;
import com.base.boot.mapper.WantedOfferMapper;
import com.base.boot.service.NotificationService;
import com.base.boot.service.WantedService;
import com.base.boot.vo.WantedOfferVO;
import com.base.boot.vo.WantedVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WantedServiceImpl extends ServiceImpl<WantedMapper, Wanted> implements WantedService {

    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ItemMapper itemMapper;
    private final WantedOfferMapper wantedOfferMapper;
    private final NotificationService notificationService;

    @Override
    public IPage<WantedVO> pagePublic(WantedQuery query, Page<Wanted> page) {
        LambdaQueryWrapper<Wanted> wrapper = buildQueryWrapper(query);
        if (query != null && query.getStatus() != null) {
            wrapper.eq(Wanted::getStatus, query.getStatus());
        } else {
            wrapper.eq(Wanted::getStatus, 1);
        }
        return toVOPage(baseMapper.selectPage(page, wrapper));
    }

    @Override
    public IPage<WantedVO> pageMy(String username, WantedQuery query, Page<Wanted> page) {
        User currentUser = requireUser(username);
        LambdaQueryWrapper<Wanted> wrapper = buildQueryWrapper(query)
                .eq(Wanted::getBuyerId, currentUser.getId());
        if (query != null && query.getStatus() != null) {
            wrapper.eq(Wanted::getStatus, query.getStatus());
        }
        return toVOPage(baseMapper.selectPage(page, wrapper));
    }

    @Override
    public IPage<WantedVO> pageAdmin(WantedQuery query, Page<Wanted> page) {
        LambdaQueryWrapper<Wanted> wrapper = buildQueryWrapper(query);
        if (query != null && query.getStatus() != null) {
            wrapper.eq(Wanted::getStatus, query.getStatus());
        }
        return toVOPage(baseMapper.selectPage(page, wrapper));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WantedVO getDetail(Long id, String currentUsernameOrNull) {
        Wanted wanted = getById(id);
        if (wanted == null) {
            throw new BusinessException(404, "求购帖不存在");
        }
        if (Objects.equals(wanted.getStatus(), 0)) {
            boolean canView = false;
            if (StringUtils.hasText(currentUsernameOrNull)) {
                User currentUser = userMapper.selectByUsername(currentUsernameOrNull);
                if (currentUser != null && (Objects.equals(wanted.getBuyerId(), currentUser.getId()) || isAdmin(currentUser.getId()))) {
                    canView = true;
                }
            }
            if (!canView) {
                throw new BusinessException(404, "该求购帖已关闭或不存在");
            }
        }
        baseMapper.incrementViewCount(id);
        wanted.setViewCount((wanted.getViewCount() != null ? wanted.getViewCount() : 0) + 1);
        return toVOList(List.of(wanted)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createWanted(String username, WantedSaveRequest request) {
        User currentUser = requireUser(username);
        validateCategory(request);

        Wanted wanted = new Wanted();
        applySaveRequest(wanted, request);
        wanted.setBuyerId(currentUser.getId());
        wanted.setStatus(1);
        wanted.setViewCount(0);
        save(wanted);
        return wanted.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateWanted(String username, Long id, WantedSaveRequest request) {
        User currentUser = requireUser(username);
        Wanted wanted = requireWantedAndOwnerOrAdmin(id, currentUser);
        validateCategory(request);
        applySaveRequest(wanted, request);
        return updateById(wanted);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(String username, Long id, Integer status) {
        if (status == null || (status != 0 && status != 1 && status != 2)) {
            throw new BusinessException(400, "状态只能设置为 0(关闭)、1(求购中) 或 2(已求到)");
        }
        User currentUser = requireUser(username);
        Wanted wanted = requireWantedAndOwnerOrAdmin(id, currentUser);
        wanted.setStatus(status);
        return updateById(wanted);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteWanted(String username, Long id) {
        User currentUser = requireUser(username);
        requireWantedAndOwnerOrAdmin(id, currentUser);
        wantedOfferMapper.delete(Wrappers.<WantedOffer>lambdaQuery().eq(WantedOffer::getWantedId, id));
        return removeById(id);
    }

    @Override
    public List<WantedOfferVO> listOffers(Long wantedId) {
        Wanted wanted = getById(wantedId);
        if (wanted == null) {
            return Collections.emptyList();
        }
        List<WantedOffer> offers = wantedOfferMapper.selectList(Wrappers.<WantedOffer>lambdaQuery()
                .eq(WantedOffer::getWantedId, wantedId)
                .orderByDesc(WantedOffer::getId));
        return toOfferVOList(offers);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WantedOfferVO createOffer(String username, WantedOfferCreateRequest request) {
        User seller = requireUser(username);
        Wanted wanted = getById(request.getWantedId());
        if (wanted == null) {
            throw new BusinessException(404, "求购帖不存在");
        }
        if (!Objects.equals(wanted.getStatus(), 1)) {
            throw new BusinessException(400, "该求购帖已结束或已关闭，暂不能响应");
        }
        if (Objects.equals(wanted.getBuyerId(), seller.getId())) {
            throw new BusinessException(400, "不能响应自己发布的求购帖");
        }
        long existingCount = wantedOfferMapper.selectCount(Wrappers.<WantedOffer>lambdaQuery()
                .eq(WantedOffer::getWantedId, wanted.getId())
                .eq(WantedOffer::getSellerId, seller.getId()));
        if (existingCount > 0) {
            throw new BusinessException(400, "你已对该求购帖提交过报价，如需修改请先删除原报价后再提交");
        }

        if (request.getItemId() != null) {
            Item item = itemMapper.selectById(request.getItemId());
            if (item == null) {
                throw new BusinessException(404, "关联的商品不存在");
            }
            if (!Objects.equals(item.getSellerId(), seller.getId())) {
                throw new BusinessException(403, "只能关联自己发布的商品");
            }
            if (!Objects.equals(item.getStatus(), 1)) {
                throw new BusinessException(400, "仅可关联处于在售状态的商品");
            }
        }

        WantedOffer offer = new WantedOffer();
        offer.setWantedId(wanted.getId());
        offer.setSellerId(seller.getId());
        offer.setItemId(request.getItemId());
        offer.setOfferPrice(request.getOfferPrice().setScale(2, RoundingMode.HALF_UP));
        offer.setMessage(request.getMessage().trim());
        wantedOfferMapper.insert(offer);

        String sellerName = displayName(seller);
        notificationService.send(wanted.getBuyerId(), "WANTED", "你的求购收到新报价",
                sellerName + " 报价 ¥" + offer.getOfferPrice() + " 响应了你的求购「" + wanted.getTitle() + "」",
                String.valueOf(wanted.getId()));

        return toOfferVOList(List.of(offer)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteOffer(String username, Long offerId) {
        User currentUser = requireUser(username);
        WantedOffer offer = wantedOfferMapper.selectById(offerId);
        if (offer == null) {
            throw new BusinessException(404, "报价响应不存在");
        }
        Wanted wanted = getById(offer.getWantedId());
        boolean isOfferAuthor = Objects.equals(offer.getSellerId(), currentUser.getId());
        boolean isWantedBuyer = wanted != null && Objects.equals(wanted.getBuyerId(), currentUser.getId());
        if (!isOfferAuthor && !isWantedBuyer && !isAdmin(currentUser.getId())) {
            throw new BusinessException(403, "无权删除该报价");
        }
        return wantedOfferMapper.deleteById(offerId) > 0;
    }

    private LambdaQueryWrapper<Wanted> buildQueryWrapper(WantedQuery query) {
        LambdaQueryWrapper<Wanted> wrapper = Wrappers.lambdaQuery();
        if (query != null) {
            if (StringUtils.hasText(query.getKeyword())) {
                String kw = query.getKeyword().trim();
                wrapper.and(w -> w.like(Wanted::getTitle, kw).or().like(Wanted::getDescription, kw));
            }
            wrapper.eq(query.getCategoryId() != null, Wanted::getCategoryId, query.getCategoryId())
                    .eq(query.getBuyerId() != null, Wanted::getBuyerId, query.getBuyerId());

            String sortBy = query.getSortBy();
            if ("price_desc".equals(sortBy) || "budget_desc".equals(sortBy)) {
                wrapper.orderByDesc(Wanted::getExpectedPrice).orderByDesc(Wanted::getId);
            } else if ("price_asc".equals(sortBy) || "budget_asc".equals(sortBy)) {
                wrapper.orderByAsc(Wanted::getExpectedPrice).orderByDesc(Wanted::getId);
            } else if ("views".equals(sortBy)) {
                wrapper.orderByDesc(Wanted::getViewCount).orderByDesc(Wanted::getId);
            } else {
                wrapper.orderByDesc(Wanted::getId);
            }
        } else {
            wrapper.orderByDesc(Wanted::getId);
        }
        return wrapper;
    }

    private void validateCategory(WantedSaveRequest request) {
        Category category = categoryMapper.selectById(request.getCategoryId());
        if (category == null || !Objects.equals(category.getStatus(), 1)) {
            throw new BusinessException(400, "所选商品分类不存在或已停用");
        }
    }

    private void applySaveRequest(Wanted wanted, WantedSaveRequest request) {
        wanted.setCategoryId(request.getCategoryId());
        wanted.setTitle(request.getTitle().trim());
        wanted.setDescription(request.getDescription());
        wanted.setReferenceImage(StringUtils.hasText(request.getReferenceImage()) ? request.getReferenceImage().trim() : null);
        wanted.setExpectedPrice(request.getExpectedPrice());
        wanted.setLocation(request.getLocation());
    }

    private IPage<WantedVO> toVOPage(IPage<Wanted> page) {
        Page<WantedVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toVOList(page.getRecords()));
        return voPage;
    }

    private List<WantedVO> toVOList(List<Wanted> records) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> categoryIds = records.stream().map(Wanted::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Category> categoryMap = categoryIds.isEmpty() ? Collections.emptyMap() :
                categoryMapper.selectBatchIds(categoryIds).stream()
                        .collect(Collectors.toMap(Category::getId, Function.identity(), (a, b) -> a));

        Set<Long> buyerIds = records.stream().map(Wanted::getBuyerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = buyerIds.isEmpty() ? Collections.emptyMap() :
                userMapper.selectBatchIds(buyerIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        Set<Long> wantedIds = records.stream().map(Wanted::getId).collect(Collectors.toSet());
        Map<Long, Long> offerCountMap = wantedOfferMapper.selectList(Wrappers.<WantedOffer>lambdaQuery()
                        .select(WantedOffer::getWantedId)
                        .in(WantedOffer::getWantedId, wantedIds))
                .stream()
                .collect(Collectors.groupingBy(WantedOffer::getWantedId, Collectors.counting()));

        return records.stream().map(w -> {
            WantedVO vo = new WantedVO();
            BeanUtils.copyProperties(w, vo);
            Category cat = categoryMap.get(w.getCategoryId());
            if (cat != null) {
                vo.setCategoryName(cat.getName());
            }
            User buyer = userMap.get(w.getBuyerId());
            if (buyer != null) {
                vo.setBuyerNickname(displayName(buyer));
                vo.setBuyerAvatar(buyer.getAvatar());
                vo.setBuyerCampusVerified(isCampusVerified(buyer));
            }
            vo.setOfferCount(offerCountMap.getOrDefault(w.getId(), 0L));
            return vo;
        }).toList();
    }

    private List<WantedOfferVO> toOfferVOList(List<WantedOffer> offers) {
        if (offers == null || offers.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> sellerIds = offers.stream().map(WantedOffer::getSellerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = sellerIds.isEmpty() ? Collections.emptyMap() :
                userMapper.selectBatchIds(sellerIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        Set<Long> itemIds = offers.stream().map(WantedOffer::getItemId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Item> itemMap = itemIds.isEmpty() ? Collections.emptyMap() :
                itemMapper.selectBatchIds(itemIds).stream()
                        .collect(Collectors.toMap(Item::getId, Function.identity(), (a, b) -> a));

        return offers.stream().map(o -> {
            WantedOfferVO vo = new WantedOfferVO();
            BeanUtils.copyProperties(o, vo);
            User seller = userMap.get(o.getSellerId());
            if (seller != null) {
                vo.setSellerNickname(displayName(seller));
                vo.setSellerAvatar(seller.getAvatar());
                vo.setSellerCampusVerified(isCampusVerified(seller));
            }
            if (o.getItemId() != null) {
                Item item = itemMap.get(o.getItemId());
                if (item != null) {
                    vo.setItemTitle(item.getTitle());
                    vo.setItemCover(item.getCoverImage());
                    vo.setItemPrice(item.getPrice());
                    vo.setItemStatus(item.getStatus());
                }
            }
            return vo;
        }).toList();
    }

    private Wanted requireWantedAndOwnerOrAdmin(Long id, User currentUser) {
        Wanted wanted = getById(id);
        if (wanted == null) {
            throw new BusinessException(404, "求购帖不存在");
        }
        if (!Objects.equals(wanted.getBuyerId(), currentUser.getId()) && !isAdmin(currentUser.getId())) {
            throw new BusinessException(403, "无权操作他人的求购帖");
        }
        return wanted;
    }

    private String displayName(User user) {
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private boolean isCampusVerified(User user) {
        return StringUtils.hasText(user.getEmail())
                && user.getEmail().toLowerCase(Locale.ROOT).endsWith("@ahu.edu.cn");
    }

    private User requireUser(String username) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return user;
    }

    private boolean isAdmin(Long userId) {
        return userMapper.selectRolesByUserId(userId).stream()
                .anyMatch(role -> "ADMIN".equals(role.getRoleCode()));
    }
}
