package com.example.farm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.common.ResultCode;
import com.example.farm.dto.MessageAddDTO;
import com.example.farm.dto.MessageReplyDTO;
import com.example.farm.entity.Goods;
import com.example.farm.entity.Message;
import com.example.farm.mapper.GoodsMapper;
import com.example.farm.mapper.MessageMapper;
import com.example.farm.service.MessageService;
import com.example.farm.vo.MessageVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    @Resource
    private GoodsMapper goodsMapper;

    // ==================== 买家：发留言 ====================
    /** 买家发留言：商品必须存在、审核通过且上架。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMessage(Integer buyerId, MessageAddDTO dto) {
        // Goods 带 @TableLogic，selectById 自动过滤 is_delete=1，查不到即视为不存在或已删除
        Goods goods = goodsMapper.selectById(dto.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在或已删除");
        }
        if (!Integer.valueOf(1).equals(goods.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商品未通过审核，暂不能留言");
        }
        if (!Integer.valueOf(1).equals(goods.getIsSale())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商品已下架，暂不能留言");
        }

        Message message = new Message();
        message.setGoodsId(goods.getId());
        message.setUserId(buyerId);
        message.setContent(StrUtil.trim(dto.getContent()));
        message.setStatus(0);
        if (baseMapper.insert(message) == 0) {
            throw new BusinessException(ResultCode.ERROR.getCode(), "留言失败，请重试");
        }
    }

    // ==================== 公开：留言列表 ====================
    /** 公开留言列表，只返回未隐藏留言。 */
    @Override
    public List<MessageVO> getPublicList(Integer goodsId) {
        return baseMapper.selectPublicList(goodsId);
    }

    // ==================== 农户：留言管理列表 ====================
    /** 农户留言管理列表，只看自己商品下的留言。 */
    @Override
    public List<MessageVO> getFarmerList(Integer farmerId, String keyword) {
        // 农户管理列表保留已隐藏留言，便于农户知道哪条被管理员处理过
        return baseMapper.selectManageList(farmerId, escapeLike(keyword));
    }

    // ==================== 农户：回复 ====================
    /** 农户回复留言：按商品归属校验权限，仅未隐藏留言可回复。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replyMessage(Integer farmerId, MessageReplyDTO dto) {
        Message message = baseMapper.selectById(dto.getMessageId());
        if (message == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "留言不存在");
        }

        Goods goods = goodsMapper.selectById(message.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在或已删除");
        }
        // 权限依据是商品归属，不是留言归属
        if (!Objects.equals(farmerId, goods.getFarmerId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!Integer.valueOf(0).equals(message.getStatus())) {
            // 阶段8验收口径：隐藏后的留言回复返回 500（业务拒绝，HTTP 仍为 200）
            throw new BusinessException(ResultCode.ERROR.getCode(), "该留言已被隐藏，无法回复");
        }

        // 条件更新：只有 status=0 才写入回复，避免与管理员隐藏并发时把留言状态改回正常
        LambdaUpdateWrapper<Message> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Message::getId, message.getId())
                .eq(Message::getStatus, 0)
                .set(Message::getReplyContent, StrUtil.trim(dto.getReplyContent()))
                .set(Message::getReplyTime, LocalDateTime.now());
        if (baseMapper.update(null, wrapper) == 0) {
            throw new BusinessException(ResultCode.ERROR.getCode(), "该留言已被隐藏，无法回复");
        }
    }

    // ==================== 管理员：留言列表 ====================
    /** 管理员留言列表，可按内容搜索。 */
    @Override
    public List<MessageVO> getAdminList(String keyword) {
        return baseMapper.selectManageList(null, escapeLike(keyword));
    }

    // ==================== 管理员：隐藏 ====================
    /** 管理员隐藏留言，条件更新保证只生效一次。 */
    @Override
    public void hideMessage(Integer messageId) {
        Message message = baseMapper.selectById(messageId);
        if (message == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "留言不存在");
        }
        if (Integer.valueOf(1).equals(message.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该留言已是隐藏状态");
        }

        // 条件更新：重复点击 / 并发隐藏时只有一次生效
        LambdaUpdateWrapper<Message> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Message::getId, messageId)
                .eq(Message::getStatus, 0)
                .set(Message::getStatus, 1);
        if (baseMapper.update(null, wrapper) == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该留言已是隐藏状态");
        }
    }

    // ==================== 买家：历史留言 ====================
    /** 买家查看自己的留言历史，包含已隐藏留言。 */
    @Override
    public List<MessageVO> getBuyerHistory(Integer buyerId) {
        return baseMapper.selectBuyerHistory(buyerId);
    }

    // ==================== 工具 ====================
    /**
     * LIKE 转义：用 ! 作为转义符，避免用户输入 % / _ 变成通配符。
     */
    private String escapeLike(String keyword) {
        String value = StrUtil.trim(keyword);
        if (StrUtil.isEmpty(value)) {
            return null;
        }
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
