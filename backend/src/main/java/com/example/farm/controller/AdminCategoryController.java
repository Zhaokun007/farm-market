package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.dto.CategoryDTO;
import com.example.farm.service.CategoryService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.CategoryVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/admin/category")
public class AdminCategoryController {

    @Resource
    private CategoryService categoryService;

    /** 管理员查询分类列表，带每个分类下的商品数量。 */
    @GetMapping("/list")
    public Result<List<CategoryVO>> list() {
        AuthUtil.checkAdmin();
        return Result.success(categoryService.adminList());
    }

    /** 新增分类。 */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody @Valid CategoryDTO dto) {
        AuthUtil.checkAdmin();
        categoryService.add(dto);
        return Result.success();
    }

    @PutMapping("/update/{id}")
    public Result<Void> update(@PathVariable Integer id,
                               @RequestBody @Valid CategoryDTO dto) {
        AuthUtil.checkAdmin();
        categoryService.update(id, dto);
        return Result.success();
    }

    /** 删除分类；分类下仍有未删除商品时由 Service 拒绝。 */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        AuthUtil.checkAdmin();
        categoryService.delete(id);
        return Result.success();
    }
}
