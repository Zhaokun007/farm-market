package com.example.farm.controller;

import com.example.farm.common.BusinessException;
import com.example.farm.common.Result;
import com.example.farm.common.ResultCode;
import com.example.farm.context.LoginUserContext;
import com.example.farm.dto.AfterSaleApplyDTO;
import com.example.farm.dto.AfterSaleHandleDTO;
import com.example.farm.service.AfterSaleService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.AfterSaleVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 订单售后：买家申请/查询，农户查询与处理；管理员列表见 AdminAfterSaleController。
 */
@RestController
@RequestMapping("/api/after-sale")
public class AfterSaleController {

    @Resource
    private AfterSaleService afterSaleService;

    /** 买家申请售后，仅已付款之后的订单可申请。 */
    @PostMapping("/apply")
    public Result<Void> apply(@RequestBody @Valid AfterSaleApplyDTO dto) {
        AuthUtil.checkBuyer();
        afterSaleService.apply(LoginUserContext.getUserId(), dto);
        return Result.success();
    }

    /** 买家查询自己的售后记录。 */
    @GetMapping("/buyer/list")
    public Result<List<AfterSaleVO>> buyerList() {
        AuthUtil.checkBuyer();
        return Result.success(afterSaleService.buyerList(LoginUserContext.getUserId()));
    }

    @GetMapping("/farmer/list")
    public Result<List<AfterSaleVO>> farmerList(
            @RequestParam(required = false) Integer status) {
        AuthUtil.checkFarmer();
        return Result.success(afterSaleService.farmerList(LoginUserContext.getUserId(), status));
    }

    /** 农户或管理员处理售后：按当前角色校验权限后交给 Service。 */
    @PutMapping("/handle")
    public Result<Void> handle(@RequestBody @Valid AfterSaleHandleDTO dto) {
        String role = LoginUserContext.getRole();
        if ("farmer".equals(role)) {
            AuthUtil.checkFarmer();
        } else if ("admin".equals(role)) {
            AuthUtil.checkAdmin();
        } else {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        afterSaleService.handle(role, LoginUserContext.getUserId(), dto);
        return Result.success();
    }
}
