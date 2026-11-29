package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.service.AfterSaleService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.AfterSaleVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 管理员售后列表：查看全部买家的售后申请并处理。
 */
@RestController
@RequestMapping("/api/admin/after-sale")
public class AdminAfterSaleController {

    @Resource
    private AfterSaleService afterSaleService;

    /** 管理员按状态查询全部买家的售后申请。 */
    @GetMapping("/list")
    public Result<List<AfterSaleVO>> list(@RequestParam(required = false) Integer status) {
        AuthUtil.checkAdmin();
        return Result.success(afterSaleService.adminList(status));
    }
}
