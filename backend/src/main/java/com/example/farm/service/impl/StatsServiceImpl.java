package com.example.farm.service.impl;

import com.example.farm.mapper.StatsMapper;
import com.example.farm.service.StatsService;
import com.example.farm.vo.AdminStatsVO;
import com.example.farm.vo.DailyStatsVO;
import com.example.farm.vo.FarmerStatsVO;
import com.example.farm.vo.GoodsRankingVO;
import com.example.farm.vo.OrderStatusStatVO;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsServiceImpl implements StatsService {

    private static final int DEFAULT_RANKING_LIMIT = 10;
    private static final int MAX_RANKING_LIMIT = 50;
    private static final int DEFAULT_TREND_DAYS = 7;
    private static final int MAX_TREND_DAYS = 30;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final String[] ORDER_STATUS_NAMES = {
            "待付款", "待发货", "已发货", "已完成", "已取消"
    };

    @Resource
    private StatsMapper statsMapper;

    // ==================== 管理员统计 ====================
    /** 管理员概览：用户、商品、有效订单与销售额。 */
    @Override
    public AdminStatsVO adminStats() {
        AdminStatsVO vo = new AdminStatsVO();
        vo.setUserCount(statsMapper.countUsers());
        vo.setGoodsCount(statsMapper.countGoods());
        vo.setOrderCount(statsMapper.countPaidOrders());
        vo.setTotalSales(normalizeMoney(statsMapper.sumPaidAmount()));
        return vo;
    }

    // ==================== 农户统计 ====================
    /** 农户概览：商品数、已付款销量与收入。 */
    @Override
    public FarmerStatsVO farmerStats(Integer farmerId) {
        FarmerStatsVO vo = new FarmerStatsVO();
        vo.setMyGoodsCount(statsMapper.countFarmerGoods(farmerId));
        vo.setMySales(statsMapper.sumFarmerSales(farmerId));
        vo.setMyIncome(normalizeMoney(statsMapper.sumFarmerIncome(farmerId)));
        return vo;
    }

    // ==================== 商品销量排行 ====================
    /** 商品销量排行：补齐名次后返回。 */
    @Override
    public List<GoodsRankingVO> goodsRanking(Integer limit) {
        List<GoodsRankingVO> ranking = statsMapper.selectGoodsRanking(normalizeLimit(limit));
        for (int i = 0; i < ranking.size(); i++) {
            ranking.get(i).setRank(i + 1);
        }
        return ranking;
    }

    // ==================== 订单状态分布 ====================
    /** 订单状态分布：补齐 0—4 全部状态。 */
    @Override
    public List<OrderStatusStatVO> orderStatusStats() {
        // 数据库只返回有订单的状态，这里补齐 0—4，前端始终得到 5 个状态
        Map<Integer, Long> countMap = new HashMap<>();
        for (OrderStatusStatVO row : statsMapper.selectOrderStatusStats()) {
            countMap.put(row.getStatus(), row.getCount());
        }

        List<OrderStatusStatVO> result = new ArrayList<>();
        for (int status = 0; status < ORDER_STATUS_NAMES.length; status++) {
            OrderStatusStatVO vo = new OrderStatusStatVO();
            vo.setStatus(status);
            vo.setStatusName(ORDER_STATUS_NAMES[status]);
            vo.setCount(countMap.getOrDefault(status, 0L));
            result.add(vo);
        }
        return result;
    }

    // ==================== 最近 N 天趋势 ====================
    /** 最近 N 天趋势：补齐缺失日期并统一金额精度。 */
    @Override
    public List<DailyStatsVO> dailyTrend(Integer days) {
        int span = normalizeDays(days);
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(span - 1L);

        Map<String, DailyStatsVO> rowMap = new HashMap<>();
        for (DailyStatsVO row : statsMapper.selectDailyTrend(start.atStartOfDay())) {
            row.setSalesAmount(normalizeMoney(row.getSalesAmount()));
            rowMap.put(row.getDate(), row);
        }

        List<DailyStatsVO> result = new ArrayList<>();
        for (int i = 0; i < span; i++) {
            String date = start.plusDays(i).format(DATE_FORMATTER);
            DailyStatsVO vo = rowMap.get(date);
            if (vo == null) {
                vo = new DailyStatsVO();
                vo.setDate(date);
                vo.setOrderCount(0L);
                vo.setSalesAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
            result.add(vo);
        }
        return result;
    }

    /**
     * SUM 无数据时为 0，统一补齐 2 位小数，避免前端出现 0 或 59.4 的展示差异。
     */
    private BigDecimal normalizeMoney(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /** 排行条数兜底：默认 10，最大 50。 */
    private int normalizeLimit(Integer limit) {
        if (limit == null || limit < 1) {
            return DEFAULT_RANKING_LIMIT;
        }
        return Math.min(limit, MAX_RANKING_LIMIT);
    }

    /** 趋势天数兜底：默认 7，最大 30。 */
    private int normalizeDays(Integer days) {
        if (days == null || days < 1) {
            return DEFAULT_TREND_DAYS;
        }
        return Math.min(days, MAX_TREND_DAYS);
    }
}
