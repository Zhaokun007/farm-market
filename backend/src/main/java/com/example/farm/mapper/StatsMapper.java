package com.example.farm.mapper;

import com.example.farm.vo.DailyStatsVO;
import com.example.farm.vo.GoodsRankingVO;
import com.example.farm.vo.OrderStatusStatVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 阶段9 统计查询：只做只读聚合，不修改业务数据。
 *
 * <p>销售额/收入/销量统一只统计 {@code order_status IN (1, 2, 3)} 的订单，
 * 即待发货、已发货、已完成；待付款（0）和已取消（4）不计入。</p>
 *
 * <p>注意：自定义 SQL 不会被 MyBatis-Plus 自动追加逻辑删除条件，
 * 所以商品统计必须手写 {@code is_delete = 0}。</p>
 */
@Mapper
public interface StatsMapper {

    /**
     * 用户总数（含管理员）。
     */
    @Select("SELECT COUNT(*) FROM `user`")
    long countUsers();

    /**
     * 商品总数：只算未逻辑删除的商品。
     */
    @Select("SELECT COUNT(*) FROM goods WHERE is_delete = 0")
    long countGoods();

    /**
     * 有效订单数：与总销售额同口径，只算已付款（1/2/3）。
     */
    @Select("SELECT COUNT(*) FROM orders WHERE order_status IN (1, 2, 3)")
    long countPaidOrders();

    /**
     * 总销售额：只算已付款口径（1/2/3）的订单。
     */
    @Select("SELECT COALESCE(SUM(total_price), 0) FROM orders WHERE order_status IN (1, 2, 3)")
    BigDecimal sumPaidAmount();

    /**
     * 农户自家商品总数：只算未逻辑删除的商品。
     */
    @Select("SELECT COUNT(*) FROM goods WHERE farmer_id = #{farmerId} AND is_delete = 0")
    long countFarmerGoods(@Param("farmerId") Integer farmerId);

    /**
     * 农户已付款口径总收入。
     */
    @Select("SELECT COALESCE(SUM(total_price), 0) FROM orders WHERE farmer_id = #{farmerId} " +
            "AND order_status IN (1, 2, 3)")
    BigDecimal sumFarmerIncome(@Param("farmerId") Integer farmerId);

    /**
     * 农户已付款口径销量：按订单明细的 num 求和。
     *
     * <p>不能直接用 {@code goods.sales}：阶段7 口径下未付款订单也会增加 sales，
     * 在本阶段会造成「页面销量」和「收入」口径不一致。</p>
     */
    @Select("SELECT COALESCE(SUM(oi.num), 0) FROM order_item oi " +
            "INNER JOIN orders o ON o.id = oi.order_id " +
            "WHERE o.farmer_id = #{farmerId} AND o.order_status IN (1, 2, 3)")
    long sumFarmerSales(@Param("farmerId") Integer farmerId);

    /**
     * 商品销量排行：只统计已付款口径，按销量从高到低，销量相同按商品 id 升序。
     *
     * <p>只保留公开可见商品（未逻辑删除、审核通过、上架中），避免首页热门商品
     * 指向已删除/未审核/已下架商品；商品名取 goods 表的当前名称。</p>
     */
    @Select("SELECT oi.goods_id AS goodsId, MAX(g.goods_name) AS goodsName, SUM(oi.num) AS salesNum " +
            "FROM order_item oi " +
            "INNER JOIN orders o ON o.id = oi.order_id " +
            "INNER JOIN goods g ON g.id = oi.goods_id " +
            "AND g.is_delete = 0 AND g.audit_status = 1 AND g.is_sale = 1 " +
            "WHERE o.order_status IN (1, 2, 3) " +
            "GROUP BY oi.goods_id " +
            "ORDER BY salesNum DESC, goodsId ASC " +
            "LIMIT #{limit}")
    List<GoodsRankingVO> selectGoodsRanking(@Param("limit") Integer limit);

    /**
     * 订单状态分布：按 order_status 分组统计全部订单。
     */
    @Select("SELECT order_status AS status, COUNT(*) AS `count` FROM orders " +
            "GROUP BY order_status ORDER BY order_status")
    List<OrderStatusStatVO> selectOrderStatusStats();

    /**
     * 每日趋势：统计指定日期之后的订单数（全部状态）和已付款销售额（1/2/3）。
     *
     * <p>start 由 Service 按“最近 N 天”计算为 LocalDateTime 零点，避免数据库时区/函数差异；
     * 结果按日期升序，缺失日期由 Service 补 0。</p>
     */
    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS date, " +
            "COUNT(*) AS orderCount, " +
            "COALESCE(SUM(CASE WHEN order_status IN (1, 2, 3) THEN total_price ELSE 0 END), 0) AS salesAmount " +
            "FROM orders WHERE create_time >= #{start} " +
            "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') " +
            "ORDER BY date")
    List<DailyStatsVO> selectDailyTrend(@Param("start") LocalDateTime start);
}
