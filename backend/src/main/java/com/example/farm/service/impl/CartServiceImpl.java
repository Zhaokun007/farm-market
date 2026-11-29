package com.example.farm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.common.ResultCode;
import com.example.farm.dto.CartAddDTO;
import com.example.farm.dto.CartNumDTO;
import com.example.farm.entity.Cart;
import com.example.farm.entity.Goods;
import com.example.farm.mapper.CartMapper;
import com.example.farm.mapper.GoodsMapper;
import com.example.farm.service.CartService;
import com.example.farm.vo.CartPreviewVO;
import com.example.farm.vo.CartVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {

    /**
     * 单次结算预览允许的最大商品行数，防止超大 cartIds 拼出过长 IN 语句。
     */
    private static final int MAX_PREVIEW_SIZE = 200;

    @Resource
    private GoodsMapper goodsMapper;

    // ==================== 加入购物车 ====================
    /** 加入购物车：校验商品状态、库存与自购，再执行插入或累加。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addToCart(Integer buyerId, CartAddDTO dto) {
        // selectById 已由 @TableLogic 过滤 is_delete=1，查不到即视为不存在
        Goods goods = goodsMapper.selectById(dto.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        // 数据字典约定：不能把自己的商品加入购物车（账号角色从 farmer 改为 buyer 时仍可能命中）
        if (buyerId.equals(goods.getFarmerId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "不能购买自己的商品");
        }
        if (!Integer.valueOf(1).equals(goods.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商品未通过审核");
        }
        if (!Integer.valueOf(1).equals(goods.getIsSale())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商品已下架");
        }
        int stock = goods.getStock() == null ? 0 : goods.getStock();
        if (stock <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "商品库存不足");
        }

        // 单条语句完成「插入或累加」，避免「先查再插」的并发窗口；
        // 累计后超过库存时抛异常，事务回滚会把本次的插入/累加一起撤销。
        baseMapper.upsertAdd(buyerId, dto.getGoodsId(), dto.getNum());
        Cart exist = selectCart(buyerId, dto.getGoodsId());
        if (exist == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "加入购物车失败，请重试");
        }
        if (exist.getNum() > stock) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "商品库存不足，最多可购买 " + stock + " 件");
        }
    }

    // ==================== 我的购物车列表 ====================
    /** 查询当前买家的购物车列表，带商品实时信息。 */
    @Override
    public List<CartVO> myCartList(Integer buyerId) {
        return baseMapper.selectCartList(buyerId);
    }

    // ==================== 修改数量 ====================
    /** 修改数量：校验归属与库存，0 表示删除。 */
    @Override
    public void updateNum(Integer buyerId, CartNumDTO dto) {
        if (dto.getNum() == null || dto.getNum() < 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "数量不能小于0");
        }
        Cart cart = getOwnCart(buyerId, dto.getCartId());

        // 传 0 直接删除
        if (dto.getNum() == 0) {
            baseMapper.deleteById(cart.getId());
            return;
        }

        Goods goods = goodsMapper.selectById(cart.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在或已删除");
        }
        int stock = goods.getStock() == null ? 0 : goods.getStock();
        if (dto.getNum() > stock) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "库存不足，最多可购买 " + stock + " 件");
        }

        if (updateCartNum(cart.getId(), buyerId, dto.getNum()) == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "购物车记录已变化，请刷新后重试");
        }
    }

    // ==================== 删除单项 ====================
    /** 删除购物车单项，校验归属。 */
    @Override
    public void deleteItem(Integer buyerId, Integer cartId) {
        Cart cart = getOwnCart(buyerId, cartId);
        baseMapper.deleteById(cart.getId());
    }

    // ==================== 清空购物车 ====================
    /** 清空当前买家的购物车。 */
    @Override
    public void clearCart(Integer buyerId) {
        baseMapper.delete(new LambdaQueryWrapper<Cart>().eq(Cart::getBuyerId, buyerId));
    }

    // ==================== 结算前预览 ====================
    /** 结算预览：校验归属、状态与库存，按农户分组汇总。 */
    @Override
    public CartPreviewVO preview(Integer buyerId, List<Integer> cartIds) {
        // 去重、忽略 null，避免前端重复传 id 导致「查回条数 != 入参条数」的误判
        List<Integer> ids = cartIds == null ? Collections.<Integer>emptyList()
                : cartIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请选择要结算的商品");
        }
        if (ids.size() > MAX_PREVIEW_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "一次最多结算 " + MAX_PREVIEW_SIZE + " 件商品");
        }

        // 归属校验：不存在的返回 404，属于别人的返回 403
        List<Cart> carts = baseMapper.selectBatchIds(ids);
        if (carts.size() != ids.size()) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "购物车记录不存在");
        }
        for (Cart cart : carts) {
            if (!buyerId.equals(cart.getBuyerId())) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        }

        List<CartVO> items = baseMapper.selectCartListByIds(buyerId, ids);
        if (items.size() != ids.size()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "购物车数据已变化，请刷新后重试");
        }

        // 逐项校验商品状态和库存
        for (CartVO item : items) {
            checkSettleable(item);
        }

        // 按 farmerId 分组，TreeMap 保证拆单顺序稳定
        Map<Integer, List<CartVO>> grouped = items.stream()
                .collect(Collectors.groupingBy(CartVO::getFarmerId, TreeMap::new, Collectors.toList()));

        CartPreviewVO previewVO = new CartPreviewVO();
        previewVO.setFarmerGroups(new ArrayList<>());
        BigDecimal totalPrice = BigDecimal.ZERO;
        int totalNum = 0;

        for (Map.Entry<Integer, List<CartVO>> entry : grouped.entrySet()) {
            List<CartVO> groupItems = entry.getValue();

            CartPreviewVO.FarmerGroup group = new CartPreviewVO.FarmerGroup();
            group.setFarmerId(entry.getKey());
            group.setFarmerName(groupItems.get(0).getFarmerName());
            group.setItems(groupItems);

            BigDecimal groupTotal = BigDecimal.ZERO;
            int groupNum = 0;
            for (CartVO item : groupItems) {
                // 价格 * 数量；单价来自商品实时价格，最终成交价由下单（阶段7）重新确认
                BigDecimal subtotal = item.getPrice().multiply(BigDecimal.valueOf(item.getNum()));
                groupTotal = groupTotal.add(subtotal);
                groupNum += item.getNum();
            }
            group.setGroupTotalPrice(groupTotal);
            group.setTotalNum(groupNum);
            previewVO.getFarmerGroups().add(group);

            totalPrice = totalPrice.add(groupTotal);
            totalNum += groupNum;
        }

        previewVO.setTotalPrice(totalPrice);
        previewVO.setTotalNum(totalNum);
        return previewVO;
    }

    // ==================== 工具 ====================
    /** 按买家与商品查询购物车记录。 */
    private Cart selectCart(Integer buyerId, Integer goodsId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getBuyerId, buyerId)
                .eq(Cart::getGoodsId, goodsId));
    }

    /**
     * 只更新 num，避免 updateById 把旧的 create_time/update_time 一并写回，
     * 导致 update_time 的 ON UPDATE CURRENT_TIMESTAMP 失效。
     */
    private int updateCartNum(Integer cartId, Integer buyerId, int num) {
        return baseMapper.update(null, new LambdaUpdateWrapper<Cart>()
                .eq(Cart::getId, cartId)
                .eq(Cart::getBuyerId, buyerId)
                .set(Cart::getNum, num));
    }

    /** 查询购物车记录并校验归属，避免操作他人购物车。 */
    private Cart getOwnCart(Integer buyerId, Integer cartId) {
        Cart cart = baseMapper.selectById(cartId);
        if (cart == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "购物车记录不存在");
        }
        if (!buyerId.equals(cart.getBuyerId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return cart;
    }

    /**
     * 结算前单项校验；商品行被物理删除（LEFT JOIN 全为 null）时也按失效处理，不抛空指针。
     */
    private void checkSettleable(CartVO item) {
        String name = item.getGoodsName() == null ? "该商品" : "商品【" + item.getGoodsName() + "】";
        if (item.getFarmerId() == null || !Integer.valueOf(0).equals(item.getIsDelete())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "不存在或已删除");
        }
        if (!Integer.valueOf(1).equals(item.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "未通过审核");
        }
        if (!Integer.valueOf(1).equals(item.getIsSale())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "已下架");
        }
        if (item.getStock() == null || item.getNum() > item.getStock()) {
            String stockDesc = item.getStock() == null ? "" : "，仅剩 " + item.getStock() + " 件";
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), name + "库存不足" + stockDesc);
        }
    }
}
