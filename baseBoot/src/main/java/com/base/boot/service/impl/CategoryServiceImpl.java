package com.base.boot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.base.boot.dto.CategorySaveRequest;
import com.base.boot.entity.Category;
import com.base.boot.entity.Item;
import com.base.boot.exception.BusinessException;
import com.base.boot.mapper.CategoryMapper;
import com.base.boot.mapper.ItemMapper;
import com.base.boot.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    private final ItemMapper itemMapper;

    @Override
    public List<Category> listEnabled() {
        return list(Wrappers.<Category>lambdaQuery()
                .eq(Category::getStatus, 1)
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));
    }

    @Override
    public List<Category> listAll() {
        return list(Wrappers.<Category>lambdaQuery()
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCategory(CategorySaveRequest request) {
        ensureUniqueName(request.getName(), null);
        Category category = new Category();
        applyRequest(category, request);
        save(category);
        return category.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateCategory(Long id, CategorySaveRequest request) {
        Category category = getById(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        ensureUniqueName(request.getName(), id);
        applyRequest(category, request);
        return updateById(category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteCategory(Long id) {
        Category category = getById(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        Long itemCount = itemMapper.selectCount(Wrappers.<Item>lambdaQuery()
                .eq(Item::getCategoryId, id));
        if (itemCount != null && itemCount > 0) {
            throw new BusinessException(400, "该分类下仍有商品，不能删除");
        }
        return removeById(id);
    }

    private void ensureUniqueName(String name, Long excludeId) {
        LambdaQueryWrapper<Category> wrapper = Wrappers.<Category>lambdaQuery()
                .eq(Category::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(Category::getId, excludeId);
        }
        if (count(wrapper) > 0) {
            throw new BusinessException(400, "分类名称已存在");
        }
    }

    private void applyRequest(Category category, CategorySaveRequest request) {
        category.setName(request.getName().trim());
        category.setIcon(request.getIcon());
        category.setSort(request.getSort() != null ? request.getSort() : 0);
        category.setStatus(request.getStatus() != null ? request.getStatus() : 1);
    }
}
