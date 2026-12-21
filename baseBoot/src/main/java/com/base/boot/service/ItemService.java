package com.base.boot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.ItemQuery;
import com.base.boot.dto.ItemSaveRequest;
import com.base.boot.entity.Item;
import com.base.boot.vo.ItemVO;

import java.util.List;

public interface ItemService extends IService<Item> {

    List<ItemVO> toVOList(List<Item> items);

    IPage<ItemVO> pagePublicItems(ItemQuery query, Page<Item> page);

    IPage<ItemVO> pageMyItems(String username, ItemQuery query, Page<Item> page);

    IPage<ItemVO> pageAdminItems(ItemQuery query, Page<Item> page);

    ItemVO getDetail(Long id, String currentUsername);

    Long createItem(String username, ItemSaveRequest request);

    boolean updateItem(String username, Long id, ItemSaveRequest request);

    boolean updateStatus(String username, Long id, Integer status);

    boolean deleteItem(String username, Long id);
}
