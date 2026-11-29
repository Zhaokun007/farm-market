package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.dto.CartAddDTO;
import com.example.farm.dto.CartNumDTO;
import com.example.farm.service.CartService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.CartPreviewVO;
import com.example.farm.vo.CartVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Resource
    private CartService cartService;

    /** 加入购物车，同一商品累加数量。 */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody @Valid CartAddDTO dto) {
        AuthUtil.checkBuyer();
        cartService.addToCart(LoginUserContext.getUserId(), dto);
        return Result.success();
    }

    /** 查询当前买家的购物车列表。 */
    @GetMapping("/list")
    public Result<List<CartVO>> list() {
        AuthUtil.checkBuyer();
        return Result.success(cartService.myCartList(LoginUserContext.getUserId()));
    }

    /** 修改购物车数量，传 0 表示删除该行。 */
    @PutMapping("/num")
    public Result<Void> updateNum(@RequestBody @Valid CartNumDTO dto) {
        AuthUtil.checkBuyer();
        cartService.updateNum(LoginUserContext.getUserId(), dto);
        return Result.success();
    }

    /** 删除购物车中的一项。 */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        AuthUtil.checkBuyer();
        cartService.deleteItem(LoginUserContext.getUserId(), id);
        return Result.success();
    }

    /** 清空当前买家的购物车。 */
    @DeleteMapping("/clear")
    public Result<Void> clear() {
        AuthUtil.checkBuyer();
        cartService.clearCart(LoginUserContext.getUserId());
        return Result.success();
    }

    /** 结算预览：按农户分组返回商品、金额和总件数。 */
    @PostMapping("/preview")
    public Result<CartPreviewVO> preview(@RequestBody List<Integer> cartIds) {
        AuthUtil.checkBuyer();
        return Result.success(cartService.preview(LoginUserContext.getUserId(), cartIds));
    }
}
