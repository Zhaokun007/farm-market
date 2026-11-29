package com.example.farm.vo;

import lombok.Data;

/**
 * 订单状态分布统计，对应 {@code GET /api/admin/stats/order-status}。
 */
@Data
public class OrderStatusStatVO {

    /**
     * 订单状态：0待付款 1待发货 2已发货 3已完成 4已取消。
     */
    private Integer status;

    /**
     * 状态中文名。
     */
    private String statusName;

    /**
     * 该状态订单数。
     */
    private Long count;
}
