package com.example.farm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.farm.entity.Cart;
import com.example.farm.vo.CartVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CartMapper extends BaseMapper<Cart> {

    /**
     * 加购：单条语句完成「插入或累加」，依赖唯一键 uk_buyer_goods，
     * 避免「先查再插」在并发下触发唯一键冲突/死锁。
     */
    @Insert("INSERT INTO cart (buyer_id, goods_id, num) VALUES (#{buyerId}, #{goodsId}, #{num}) " +
            "ON DUPLICATE KEY UPDATE num = num + #{num}")
    int upsertAdd(@Param("buyerId") Integer buyerId,
                  @Param("goodsId") Integer goodsId,
                  @Param("num") Integer num);

    /**
     * 联表查询购物车列表，带商品最新信息。
     * 刻意不写 g.is_delete = 0：商品被逻辑删除后仍要能查出来，交给前端置灰、由预览接口拦截结算。
     */
    @Select("SELECT c.id AS id, c.goods_id AS goodsId, c.num, c.create_time AS createTime, " +
            "g.goods_name AS goodsName, g.image_url AS imageUrl, g.origin AS origin, " +
            "g.price, g.unit, g.stock, " +
            "g.farmer_id AS farmerId, COALESCE(NULLIF(u.name, ''), u.username) AS farmerName, " +
            "g.audit_status AS auditStatus, g.is_sale AS isSale, g.is_delete AS isDelete " +
            "FROM cart c " +
            "LEFT JOIN goods g ON c.goods_id = g.id " +
            "LEFT JOIN `user` u ON g.farmer_id = u.id " +
            "WHERE c.buyer_id = #{buyerId} " +
            "ORDER BY c.create_time DESC, c.id DESC")
    List<CartVO> selectCartList(@Param("buyerId") Integer buyerId);

    /**
     * 按 cartId 集合查询详情（用于结算预览），排序固定，保证分组结果稳定。
     */
    @Select("<script>" +
            "SELECT c.id AS id, c.goods_id AS goodsId, c.num, c.create_time AS createTime, " +
            "g.goods_name AS goodsName, g.image_url AS imageUrl, g.origin AS origin, " +
            "g.price, g.unit, g.stock, " +
            "g.farmer_id AS farmerId, COALESCE(NULLIF(u.name, ''), u.username) AS farmerName, " +
            "g.audit_status AS auditStatus, g.is_sale AS isSale, g.is_delete AS isDelete " +
            "FROM cart c " +
            "LEFT JOIN goods g ON c.goods_id = g.id " +
            "LEFT JOIN `user` u ON g.farmer_id = u.id " +
            "WHERE c.buyer_id = #{buyerId} AND c.id IN " +
            "<foreach collection='cartIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            " ORDER BY c.id" +
            "</script>")
    List<CartVO> selectCartListByIds(@Param("buyerId") Integer buyerId, @Param("cartIds") List<Integer> cartIds);
}
