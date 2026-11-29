package com.example.farm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.farm.entity.Message;
import com.example.farm.vo.MessageVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface MessageMapper extends BaseMapper<Message> {

    /**
     * 公开列表：只查 status=0，且商品必须公开可见（未删除、审核通过、上架中）；
     * 按时间倒序，联 `user` 带出留言人昵称和头像。
     */
    @Select("SELECT m.id, m.goods_id AS goodsId, g.goods_name AS goodsName, " +
            "m.user_id AS userId, COALESCE(NULLIF(u.name, ''), u.username) AS userName, " +
            "u.avatar AS userAvatar, " +
            "m.content, m.reply_content AS replyContent, m.reply_time AS replyTime, " +
            "m.status, m.create_time AS createTime " +
            "FROM message m " +
            "LEFT JOIN `user` u ON m.user_id = u.id " +
            "LEFT JOIN goods g ON m.goods_id = g.id " +
            "WHERE m.goods_id = #{goodsId} AND m.status = 0 " +
            "AND g.is_delete = 0 AND g.audit_status = 1 AND g.is_sale = 1 " +
            "ORDER BY m.create_time DESC, m.id DESC")
    List<MessageVO> selectPublicList(@Param("goodsId") Integer goodsId);

    /**
     * 农户/管理员列表：农户只能看自己商品下的留言（传 farmerId），管理员看全部（传 null）。
     */
    @Select("<script>" +
            "SELECT m.id, m.goods_id AS goodsId, g.goods_name AS goodsName, " +
            "m.user_id AS userId, COALESCE(NULLIF(u.name, ''), u.username) AS userName, " +
            "u.avatar AS userAvatar, " +
            "m.content, m.reply_content AS replyContent, m.reply_time AS replyTime, " +
            "m.status, m.create_time AS createTime " +
            "FROM message m " +
            "LEFT JOIN `user` u ON m.user_id = u.id " +
            "LEFT JOIN goods g ON m.goods_id = g.id " +
            "<where>" +
            "<if test='farmerId != null'> AND g.farmer_id = #{farmerId} </if>" +
            "<if test='keyword != null and keyword != \"\"'> AND m.content LIKE CONCAT('%', #{keyword}, '%') ESCAPE '!' </if>" +
            "</where>" +
            " ORDER BY m.create_time DESC, m.id DESC " +
            "</script>")
    List<MessageVO> selectManageList(@Param("farmerId") Integer farmerId,
                                     @Param("keyword") String keyword);

    /**
     * 买家历史：当前买家自己发过的全部留言（含已隐藏），联商品表带出商品名。
     */
    @Select("SELECT m.id, m.goods_id AS goodsId, g.goods_name AS goodsName, " +
            "m.user_id AS userId, COALESCE(NULLIF(u.name, ''), u.username) AS userName, " +
            "u.avatar AS userAvatar, " +
            "m.content, m.reply_content AS replyContent, m.reply_time AS replyTime, " +
            "m.status, m.create_time AS createTime " +
            "FROM message m " +
            "LEFT JOIN `user` u ON m.user_id = u.id " +
            "LEFT JOIN goods g ON m.goods_id = g.id " +
            "WHERE m.user_id = #{buyerId} " +
            "ORDER BY m.create_time DESC, m.id DESC")
    List<MessageVO> selectBuyerHistory(@Param("buyerId") Integer buyerId);
}
