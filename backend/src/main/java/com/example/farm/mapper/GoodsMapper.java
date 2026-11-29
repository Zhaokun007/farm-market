package com.example.farm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.farm.entity.Goods;
import com.example.farm.vo.GoodsVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface GoodsMapper extends BaseMapper<Goods> {

    @Select("<script>" +
            "SELECT g.id, g.category_id AS categoryId, c.category_name AS categoryName, " +
            "g.farmer_id AS farmerId, COALESCE(NULLIF(u.name, ''), u.username) AS farmerName, " +
            "g.goods_name AS goodsName, " +
            "g.price, g.unit, g.stock, g.origin, g.intro, g.image_url AS imageUrl, " +
            "g.audit_status AS auditStatus, g.reject_reason AS rejectReason, " +
            "g.audit_time AS auditTime, g.audit_user_id AS auditUserId, " +
            "g.is_sale AS isSale, g.sales, g.plant_time AS plantTime, g.trace_info AS traceInfo, " +
            "g.create_time AS createTime, g.update_time AS updateTime " +
            "FROM goods g " +
            "LEFT JOIN category c ON g.category_id = c.id " +
            "LEFT JOIN `user` u ON g.farmer_id = u.id " +
            "WHERE g.is_delete = 0 " +
            "<if test='auditStatus != null'> AND g.audit_status = #{auditStatus} </if>" +
            "<if test='isSale != null'> AND g.is_sale = #{isSale} </if>" +
            "<if test='categoryId != null'> AND g.category_id = #{categoryId} </if>" +
            "<if test='farmerId != null'> AND g.farmer_id = #{farmerId} </if>" +
            "<if test='keyword != null and keyword != \"\"'> AND g.goods_name LIKE CONCAT('%', #{keyword}, '%') ESCAPE '!' </if>" +
            "<choose>" +
            "<when test='sortBy == \"sales\"'> ORDER BY g.sales DESC, g.id DESC </when>" +
            "<when test='sortBy == \"priceAsc\"'> ORDER BY g.price ASC, g.id DESC </when>" +
            "<when test='sortBy == \"priceDesc\"'> ORDER BY g.price DESC, g.id DESC </when>" +
            "<otherwise> ORDER BY g.create_time DESC, g.id DESC </otherwise>" +
            "</choose>" +
            "</script>")
    IPage<GoodsVO> selectGoodsPage(Page<GoodsVO> page,
                                   @Param("auditStatus") Integer auditStatus,
                                   @Param("isSale") Integer isSale,
                                   @Param("categoryId") Integer categoryId,
                                   @Param("farmerId") Integer farmerId,
                                   @Param("keyword") String keyword,
                                   @Param("sortBy") String sortBy);

    /** 按 id 查询未逻辑删除的商品详情，联表带出分类名与农户名。 */
    @Select("SELECT g.id, g.category_id AS categoryId, c.category_name AS categoryName, " +
            "g.farmer_id AS farmerId, COALESCE(NULLIF(u.name, ''), u.username) AS farmerName, " +
            "g.goods_name AS goodsName, " +
            "g.price, g.unit, g.stock, g.origin, g.intro, g.image_url AS imageUrl, " +
            "g.audit_status AS auditStatus, g.reject_reason AS rejectReason, " +
            "g.audit_time AS auditTime, g.audit_user_id AS auditUserId, " +
            "g.is_sale AS isSale, g.sales, g.plant_time AS plantTime, g.trace_info AS traceInfo, " +
            "g.create_time AS createTime, g.update_time AS updateTime " +
            "FROM goods g " +
            "LEFT JOIN category c ON g.category_id = c.id " +
            "LEFT JOIN `user` u ON g.farmer_id = u.id " +
            "WHERE g.id = #{id} AND g.is_delete = 0")
    GoodsVO selectGoodsDetail(@Param("id") Integer id);
}
