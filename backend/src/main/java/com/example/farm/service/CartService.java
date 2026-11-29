package com.example.farm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.farm.dto.CartAddDTO;
import com.example.farm.dto.CartNumDTO;
import com.example.farm.entity.Cart;
import com.example.farm.vo.CartPreviewVO;
import com.example.farm.vo.CartVO;

import java.util.List;

public interface CartService extends IService<Cart> {

    /** 加入购物车；同商品累加，并校验商品状态与库存。 */
    void addToCart(Integer buyerId, CartAddDTO dto);

    /** 查询当前买家的购物车列表。 */
    List<CartVO> myCartList(Integer buyerId);

    /** 修改购物车数量，0 表示删除。 */
    void updateNum(Integer buyerId, CartNumDTO dto);

    /** 删除购物车记录。 */
    void deleteItem(Integer buyerId, Integer cartId);

    /** 清空当前买家的购物车。 */
    void clearCart(Integer buyerId);

    /** 结算预览：校验状态与库存后按农户分组。 */
    CartPreviewVO preview(Integer buyerId, List<Integer> cartIds);
}
