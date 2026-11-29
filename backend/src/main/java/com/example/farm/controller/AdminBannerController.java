package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.dto.BannerDTO;
import com.example.farm.service.BannerService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.BannerVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 管理员轮播图管理。
 */
@RestController
@RequestMapping("/api/admin/banner")
public class AdminBannerController {

    @Resource
    private BannerService bannerService;

    /** 管理员查询全部轮播图，包含禁用中的记录。 */
    @GetMapping("/list")
    public Result<List<BannerVO>> list() {
        AuthUtil.checkAdmin();
        return Result.success(bannerService.adminList());
    }

    /** 新增轮播图。 */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody @Valid BannerDTO dto) {
        AuthUtil.checkAdmin();
        bannerService.add(dto);
        return Result.success();
    }

    /** 修改轮播图。 */
    @PutMapping("/update/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody @Valid BannerDTO dto) {
        AuthUtil.checkAdmin();
        bannerService.update(id, dto);
        return Result.success();
    }

    /** 删除轮播图。 */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        AuthUtil.checkAdmin();
        bannerService.delete(id);
        return Result.success();
    }

    @PutMapping("/status/{id}")
    public Result<Void> updateStatus(@PathVariable Integer id,
                                     @RequestParam Integer status) {
        AuthUtil.checkAdmin();
        bannerService.updateStatus(id, status);
        return Result.success();
    }
}
