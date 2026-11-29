package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.service.StatsService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.AdminStatsVO;
import com.example.farm.vo.DailyStatsVO;
import com.example.farm.vo.FarmerStatsVO;
import com.example.farm.vo.GoodsRankingVO;
import com.example.farm.vo.OrderStatusStatVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 阶段9 统计接口：
 * 管理员看全站统计，农户只能看自己的经营统计，商品销量排行游客可访问（已加入白名单）。
 */
@RestController
@RequestMapping("/api")
public class StatsController {

    @Resource
    private StatsService statsService;

    /** 管理员全站统计：用户数、商品数、有效订单数与销售额。 */
    @GetMapping("/admin/stats")
    public Result<AdminStatsVO> adminStats() {
        AuthUtil.checkAdmin();
        return Result.success(statsService.adminStats());
    }

    /**
     * 订单状态分布：管理员看全站，包含 0 笔的状态。
     */
    @GetMapping("/admin/stats/order-status")
    public Result<List<OrderStatusStatVO>> adminOrderStatusStats() {
        AuthUtil.checkAdmin();
        return Result.success(statsService.orderStatusStats());
    }

    /**
     * 最近 N 天订单数/销售额趋势，days 默认 7、最大 30。
     */
    @GetMapping("/admin/stats/trend")
    public Result<List<DailyStatsVO>> adminDailyTrend(
            @RequestParam(defaultValue = "7") Integer days) {
        AuthUtil.checkAdmin();
        return Result.success(statsService.dailyTrend(days));
    }

    /** 农户经营统计：只统计当前登录农户自己的数据，防止越权查看他人收入。 */
    @GetMapping("/stats/farmer")
    public Result<FarmerStatsVO> farmerStats() {
        AuthUtil.checkFarmer();
        // 只按当前登录农户统计，不接受前端传 farmerId，避免越权查看别人的收入
        return Result.success(statsService.farmerStats(LoginUserContext.getUserId()));
    }

    /**
     * 热门商品排行：游客可访问，limit 默认 10，服务端最大 50。
     */
    @GetMapping("/stats/goods/ranking")
    public Result<List<GoodsRankingVO>> goodsRanking(
            @RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(statsService.goodsRanking(limit));
    }
}
