package com.example.farm.controller;

import com.example.farm.common.PageResult;
import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.dto.GoodsAuditDTO;
import com.example.farm.service.GoodsService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.GoodsVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin/goods")
public class AdminGoodsController {

    @Resource
    private GoodsService goodsService;

    @GetMapping("/list")
    public Result<PageResult<GoodsVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(required = false) String keyword) {
        AuthUtil.checkAdmin();
        return Result.success(goodsService.adminList(pageNum, pageSize, auditStatus, keyword));
    }

    /** 审核商品：通过或驳回，驳回时必须填写理由。 */
    @PutMapping("/audit")
    public Result<Void> audit(@RequestBody @Valid GoodsAuditDTO dto) {
        AuthUtil.checkAdmin();
        goodsService.audit(dto, LoginUserContext.getUserId());
        return Result.success();
    }
}
