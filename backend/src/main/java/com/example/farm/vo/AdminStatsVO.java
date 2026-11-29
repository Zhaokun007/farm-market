package com.example.farm.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 管理员全站统计，对应 {@code GET /api/admin/stats}。
 */
@Data
public class AdminStatsVO {

    /**
     * 用户总数（user 表全量，含管理员和封禁用户）。
     */
    private Long userCount;

    /**
     * 商品总数（只算未逻辑删除的 goods）。
     */
    private Long goodsCount;

    /**
     * 有效订单数：只统计 order_status IN (1, 2, 3)，与 totalSales 同口径。
     */
    private Long orderCount;

    /**
     * 总销售额，只统计 order_status IN (1, 2, 3) 的订单，单位元，保留 2 位小数。
     */
    private BigDecimal totalSales;
}
