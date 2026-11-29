package com.example.farm.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 每日订单/销售额趋势，对应 {@code GET /api/admin/stats/trend}。
 */
@Data
public class DailyStatsVO {

    /**
     * 日期，格式 yyyy-MM-dd。
     */
    private String date;

    /**
     * 当日创建的订单数（全部状态）。
     */
    private Long orderCount;

    /**
     * 当日已付款订单销售额（order_status IN (1,2,3)），保留 2 位小数。
     */
    private BigDecimal salesAmount;
}
