package com.example.farm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.farm.dto.CategoryDTO;
import com.example.farm.entity.Category;
import com.example.farm.vo.CategoryVO;

import java.util.List;

public interface CategoryService extends IService<Category> {

    /**
     * 公开：分类列表，按 sort 升序
     */
    List<CategoryVO> publicList();

    /**
     * 管理员：分类列表，带商品数量
     */
    List<CategoryVO> adminList();

    /**
     * 管理员：新增分类
     */
    void add(CategoryDTO dto);

    /**
     * 管理员：修改分类
     */
    void update(Integer id, CategoryDTO dto);

    /**
     * 管理员：删除分类，有商品则拒绝
     */
    void delete(Integer id);
}
