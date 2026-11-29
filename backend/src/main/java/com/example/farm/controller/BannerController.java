package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.service.BannerService;
import com.example.farm.vo.BannerVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 前台轮播图：只返回启用中的 banner，游客可访问（已加入白名单）。
 */
@RestController
@RequestMapping("/api/banner")
public class BannerController {

    @Resource
    private BannerService bannerService;

    /** 前台查询启用中的轮播图，游客可访问。 */
    @GetMapping("/list")
    public Result<List<BannerVO>> list() {
        return Result.success(bannerService.publicList());
    }
}
