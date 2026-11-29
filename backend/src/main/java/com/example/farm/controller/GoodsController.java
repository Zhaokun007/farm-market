package com.example.farm.controller;

import com.example.farm.common.PageResult;
import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.dto.GoodsDTO;
import com.example.farm.service.GoodsService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.GoodsVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    @Resource
    private GoodsService goodsService;

    // ==================== 农户接口 ====================
    /** 农户发布商品，初始为待审核。 */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody @Valid GoodsDTO dto) {
        AuthUtil.checkFarmer();
        goodsService.farmerAdd(dto, LoginUserContext.getUserId());
        return Result.success();
    }

    /** 农户修改自己的商品，修改后重新回到待审核。 */
    @PutMapping("/update/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody @Valid GoodsDTO dto) {
        AuthUtil.checkFarmer();
        goodsService.farmerUpdate(id, dto, LoginUserContext.getUserId());
        return Result.success();
    }

    /** 农户上架或下架自己的商品。 */
    @PutMapping("/sale/{id}")
    public Result<Void> sale(@PathVariable Integer id, @RequestParam Integer isSale) {
        AuthUtil.checkFarmer();
        goodsService.farmerSale(id, isSale, LoginUserContext.getUserId());
        return Result.success();
    }

    /** 农户逻辑删除自己的商品。 */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        AuthUtil.checkFarmer();
        goodsService.farmerDelete(id, LoginUserContext.getUserId());
        return Result.success();
    }

    @GetMapping("/my/list")
    public Result<PageResult<GoodsVO>> myList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(required = false) String keyword) {
        AuthUtil.checkFarmer();
        return Result.success(goodsService.farmerList(pageNum, pageSize,
                LoginUserContext.getUserId(), auditStatus, keyword));
    }

    /** 农户查看自己的商品详情，包含审核状态与驳回原因。 */
    @GetMapping("/my/detail/{id}")
    public Result<GoodsVO> myDetail(@PathVariable Integer id) {
        AuthUtil.checkFarmer();
        return Result.success(goodsService.farmerDetail(id, LoginUserContext.getUserId()));
    }

    // ==================== 公开接口 ====================
    @GetMapping("/list")
    public Result<PageResult<GoodsVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "latest") String sortBy) {
        return Result.success(goodsService.publicList(pageNum, pageSize, categoryId, keyword, sortBy));
    }

    /** 公开商品详情：只返回审核通过且上架中的商品。 */
    @GetMapping("/detail/{id}")
    public Result<GoodsVO> detail(@PathVariable Integer id) {
        return Result.success(goodsService.publicDetail(id));
    }
}
