package com.example.farm.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 农户经营统计，对应 {@code GET /api/stats/farmer}。
 *
 * <p>收入/销量只统计 order_status IN (1, 2, 3) 的订单，与管理员的销售额口径一致。</p>
 */
@Data
public class FarmerStatsVO {

    /**
     * 自家商品总数（只算未逻辑删除的 goods）。
     */
    private Long myGoodsCount;

    /**
     * 总销量：按订单明细 order_item.num 求和（已付款口径），不是订单数。
     */
    private Long mySales;

    /**
     * 总收入：订单 total_price 求和（已付款口径），单位元，保留 2 位小数。
     */
    private BigDecimal myIncome;
}
