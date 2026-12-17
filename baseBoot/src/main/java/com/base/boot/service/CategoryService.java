package com.base.boot.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.CategorySaveRequest;
import com.base.boot.entity.Category;

import java.util.List;

public interface CategoryService extends IService<Category> {

    List<Category> listEnabled();

    List<Category> listAll();

    Long createCategory(CategorySaveRequest request);

    boolean updateCategory(Long id, CategorySaveRequest request);

    boolean deleteCategory(Long id);
}
