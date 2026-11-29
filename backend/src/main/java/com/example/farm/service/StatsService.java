package com.example.farm.service;

import com.example.farm.vo.AdminStatsVO;
import com.example.farm.vo.DailyStatsVO;
import com.example.farm.vo.FarmerStatsVO;
import com.example.farm.vo.GoodsRankingVO;
import com.example.farm.vo.OrderStatusStatVO;

import java.util.List;

public interface StatsService {

    /**
     * 管理员全站统计。
     */
    AdminStatsVO adminStats();

    /**
     * 当前农户自己的经营统计，不能查看其他农户。
     */
    FarmerStatsVO farmerStats(Integer farmerId);

    /**
     * 商品销量排行（热门商品），limit 超出范围时按服务端上限截断。
     */
    List<GoodsRankingVO> goodsRanking(Integer limit);

    /**
     * 订单状态分布（包含 0 笔的状态，按状态顺序返回）。
     */
    List<OrderStatusStatVO> orderStatusStats();

    /**
     * 最近 N 天订单数/销售额趋势，缺失日期补 0。
     */
    List<DailyStatsVO> dailyTrend(Integer days);
}
