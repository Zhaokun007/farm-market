package com.example.farm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.common.ResultCode;
import com.example.farm.dto.AfterSaleApplyDTO;
import com.example.farm.dto.AfterSaleHandleDTO;
import com.example.farm.entity.AfterSale;
import com.example.farm.entity.Order;
import com.example.farm.mapper.AfterSaleMapper;
import com.example.farm.mapper.OrderMapper;
import com.example.farm.service.AfterSaleService;
import com.example.farm.vo.AfterSaleVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AfterSaleServiceImpl extends ServiceImpl<AfterSaleMapper, AfterSale>
        implements AfterSaleService {

    /**
     * 只有已付款之后的订单可以申请售后：1 待发货、2 已发货、3 已完成。
     */
    private static final Set<Integer> ALLOWED_ORDER_STATUS =
            new HashSet<>(Arrays.asList(1, 2, 3));

    @Resource
    private OrderMapper orderMapper;

    /** 买家申请售后：校验订单归属、状态以及是否已有处理中的申请。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(Integer buyerId, AfterSaleApplyDTO dto) {
        Order order = orderMapper.selectById(dto.getOrderId());
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "订单不存在");
        }
        if (!Objects.equals(order.getBuyerId(), buyerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!ALLOWED_ORDER_STATUS.contains(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "待付款或已取消的订单不支持售后");
        }

        Long activeCount = baseMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getOrderId, order.getId())
                .in(AfterSale::getStatus, 0, 1));
        if (activeCount != null && activeCount > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "该订单已有售后申请，请等待处理");
        }

        AfterSale record = new AfterSale();
        record.setOrderId(order.getId());
        record.setOrderNo(order.getOrderNo());
        record.setBuyerId(buyerId);
        record.setFarmerId(order.getFarmerId());
        record.setType(dto.getType());
        record.setReason(StrUtil.trim(dto.getReason()));
        record.setStatus(0);
        baseMapper.insert(record);
    }

    /** 查询当前买家的售后列表。 */
    @Override
    public List<AfterSaleVO> buyerList(Integer buyerId) {
        return listWithStatus(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getBuyerId, buyerId), null);
    }

    /** 查询当前农户的售后列表，可按状态筛选。 */
    @Override
    public List<AfterSaleVO> farmerList(Integer farmerId, Integer status) {
        return listWithStatus(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getFarmerId, farmerId), status);
    }

    /** 管理员查询全部售后列表，可按状态筛选。 */
    @Override
    public List<AfterSaleVO> adminList(Integer status) {
        return listWithStatus(new LambdaQueryWrapper<>(), status);
    }

    /** 处理售后：校验处理权限与当前状态，拒绝时必须填写处理说明。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(String role, Integer userId, AfterSaleHandleDTO dto) {
        AfterSale record = baseMapper.selectById(dto.getAfterSaleId());
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "售后申请不存在");
        }
        // 农户只能处理自己订单的售后；管理员可以处理全部
        if ("farmer".equals(role) && !Objects.equals(record.getFarmerId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!Integer.valueOf(0).equals(record.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该售后申请已处理");
        }
        if (Integer.valueOf(2).equals(dto.getStatus()) && StrUtil.isBlank(dto.getHandleRemark())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "拒绝售后时请填写处理说明");
        }

        int rows = baseMapper.update(null, new LambdaUpdateWrapper<AfterSale>()
                .eq(AfterSale::getId, dto.getAfterSaleId())
                .eq(AfterSale::getStatus, 0)
                .set(AfterSale::getStatus, dto.getStatus())
                .set(AfterSale::getHandleRemark, StrUtil.trim(dto.getHandleRemark())));
        if (rows == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "售后状态已变化，请刷新后重试");
        }
    }

    /** 按状态查询售后并转 VO，同时校验状态取值范围。 */
    private List<AfterSaleVO> listWithStatus(LambdaQueryWrapper<AfterSale> wrapper, Integer status) {
        if (status != null) {
            if (status < 0 || status > 2) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "售后状态不合法");
            }
            wrapper.eq(AfterSale::getStatus, status);
        }
        wrapper.orderByDesc(AfterSale::getCreateTime).orderByDesc(AfterSale::getId);
        return baseMapper.selectList(wrapper).stream().map(this::toVO).collect(Collectors.toList());
    }

    /** 售后实体转 VO。 */
    private AfterSaleVO toVO(AfterSale record) {
        AfterSaleVO vo = new AfterSaleVO();
        vo.setId(record.getId());
        vo.setOrderId(record.getOrderId());
        vo.setOrderNo(record.getOrderNo());
        vo.setType(record.getType());
        vo.setReason(record.getReason());
        vo.setStatus(record.getStatus());
        vo.setHandleRemark(record.getHandleRemark());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }
}
