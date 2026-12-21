package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.base.boot.entity.Category;
import com.base.boot.entity.Item;
import com.base.boot.entity.Order;
import com.base.boot.mapper.CategoryMapper;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.mapper.OrderMapper;
import com.base.boot.mapper.UserMapper;
import com.base.boot.service.DashboardService;
import com.base.boot.vo.DashboardStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final ItemMapper itemMapper;
    private final OrderMapper orderMapper;

    @Override
    public DashboardStatsVO getAdminStats() {
        DashboardStatsVO vo = new DashboardStatsVO();
        vo.setUserCount(userMapper.selectCount(null));

        List<Item> items = itemMapper.selectList(Wrappers.<Item>lambdaQuery()
                .select(Item::getCategoryId, Item::getStatus));
        vo.setTotalItemCount((long) items.size());
        vo.setOnSaleItemCount(items.stream().filter(i -> Objects.equals(i.getStatus(), 1)).count());

        List<Category> categories = categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));
        Map<Long, Long> itemCountByCat = items.stream()
                .filter(i -> i.getCategoryId() != null)
                .collect(Collectors.groupingBy(Item::getCategoryId, Collectors.counting()));
        vo.setCategoryStats(categories.stream()
                .map(c -> new DashboardStatsVO.CategoryStatVO(
                        c.getId(), c.getName(), itemCountByCat.getOrDefault(c.getId(), 0L)))
                .toList());

        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .select(Order::getStatus, Order::getPayStatus, Order::getPayAmount, Order::getCreateTime));
        vo.setTotalOrderCount((long) orders.size());

        long paidCount = 0L;
        long completedCount = 0L;
        BigDecimal totalGmv = BigDecimal.ZERO;
        Map<Integer, Long> statusCountMap = new LinkedHashMap<>();
        for (int s : new int[]{0, 1, 2, 4, 5}) {
            statusCountMap.put(s, 0L);
        }

        LocalDate today = LocalDate.now();
        LocalDate startDay = today.minusDays(6);
        Map<LocalDate, Long> dailyOrderCount = new LinkedHashMap<>();
        Map<LocalDate, BigDecimal> dailyAmount = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = startDay.plusDays(i);
            dailyOrderCount.put(d, 0L);
            dailyAmount.put(d, BigDecimal.ZERO);
        }

        for (Order o : orders) {
            if (o.getStatus() != null) {
                statusCountMap.merge(o.getStatus(), 1L, Long::sum);
            }
            boolean isValidPaid = Objects.equals(o.getPayStatus(), 1) && !Objects.equals(o.getStatus(), 5);
            if (isValidPaid) {
                paidCount++;
                if (o.getPayAmount() != null) {
                    totalGmv = totalGmv.add(o.getPayAmount());
                }
            }
            if (Objects.equals(o.getStatus(), 4)) {
                completedCount++;
            }
            if (o.getCreateTime() != null) {
                LocalDate day = o.getCreateTime().toLocalDate();
                if (!day.isBefore(startDay) && !day.isAfter(today)) {
                    dailyOrderCount.merge(day, 1L, Long::sum);
                    if (isValidPaid && o.getPayAmount() != null) {
                        dailyAmount.merge(day, o.getPayAmount(), BigDecimal::add);
                    }
                }
            }
        }

        vo.setPaidOrderCount(paidCount);
        vo.setCompletedOrderCount(completedCount);
        vo.setTotalGmv(totalGmv);

        vo.setOrderStatusStats(List.of(
                new DashboardStatsVO.StatusStatVO(0, "待支付", statusCountMap.get(0)),
                new DashboardStatsVO.StatusStatVO(1, "待交付", statusCountMap.get(1)),
                new DashboardStatsVO.StatusStatVO(2, "待收货", statusCountMap.get(2)),
                new DashboardStatsVO.StatusStatVO(4, "已完成", statusCountMap.get(4)),
                new DashboardStatsVO.StatusStatVO(5, "已取消", statusCountMap.get(5))
        ));

        List<DashboardStatsVO.DailyTrendVO> trends = new ArrayList<>(7);
        for (LocalDate d : dailyOrderCount.keySet()) {
            trends.add(new DashboardStatsVO.DailyTrendVO(
                    d.format(DAY_FMT), dailyOrderCount.get(d), dailyAmount.get(d)));
        }
        vo.setDailyTrends(trends);
        return vo;
    }
}
