package com.example.farm.vo;

import lombok.Data;

/**
 * 商品销量排行（热门商品），只统计已付款口径的订单。
 */
@Data
public class GoodsRankingVO {

    /**
     * 名次，从 1 开始。
     */
    private Integer rank;

    private Integer goodsId;

    /**
     * 商品名快照：同一商品可能有多条快照，取最近下单时的名称。
     */
    private String goodsName;

    /**
     * 已付款口径销量（order_item.num 求和）。
     */
    private Long salesNum;
}
