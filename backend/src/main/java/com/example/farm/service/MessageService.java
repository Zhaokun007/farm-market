package com.example.farm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.farm.dto.MessageAddDTO;
import com.example.farm.dto.MessageReplyDTO;
import com.example.farm.entity.Message;
import com.example.farm.vo.MessageVO;

import java.util.List;

public interface MessageService extends IService<Message> {

    /**
     * 买家发留言：商品必须存在、未删除、审核通过且上架中。
     */
    void addMessage(Integer buyerId, MessageAddDTO dto);

    /**
     * 公开留言列表：只查 status=0，游客可访问。
     */
    List<MessageVO> getPublicList(Integer goodsId);

    /**
     * 农户留言管理列表：只查自己商品下的留言。
     */
    List<MessageVO> getFarmerList(Integer farmerId, String keyword);

    /**
     * 农户回复：以留言所属商品的 farmer_id 校验归属。
     */
    void replyMessage(Integer farmerId, MessageReplyDTO dto);

    /**
     * 管理员留言列表：全部商品。
     */
    List<MessageVO> getAdminList(String keyword);

    /**
     * 管理员隐藏：status 置 1，公开列表不再返回。
     */
    void hideMessage(Integer messageId);

    /**
     * 买家历史：自己发过的全部留言，带商品名。
     */
    List<MessageVO> getBuyerHistory(Integer buyerId);
}
