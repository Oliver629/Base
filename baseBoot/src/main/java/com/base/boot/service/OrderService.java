package com.base.boot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.OrderCreateRequest;
import com.base.boot.dto.OrderQuery;
import com.base.boot.entity.Order;
import com.base.boot.vo.OrderVO;

public interface OrderService extends IService<Order> {

    OrderVO createOrder(String username, OrderCreateRequest request);

    OrderVO getDetail(String username, String orderNo);

    IPage<OrderVO> pageBoughtOrders(String username, OrderQuery query, Page<Order> page);

    IPage<OrderVO> pageSoldOrders(String username, OrderQuery query, Page<Order> page);

    IPage<OrderVO> pageAdminOrders(OrderQuery query, Page<Order> page);

    OrderVO cancelOrder(String username, String orderNo, String reason);

    OrderVO deliverOrder(String username, String orderNo);

    OrderVO confirmReceive(String username, String orderNo);

    /** 超时未完成支付的订单自动关闭并释放库存。 */
    int closeExpiredOrders();
}
