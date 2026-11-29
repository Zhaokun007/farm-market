package com.example.farm.controller;

import com.example.farm.common.PageResult;
import com.example.farm.common.Result;
import com.example.farm.service.OrderService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.utils.ExcelExportUtil;
import com.example.farm.vo.OrderExportVO;
import com.example.farm.vo.OrderVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

@RestController
@RequestMapping("/api/admin/order")
public class AdminOrderController {

    @Resource
    private OrderService orderService;

    @GetMapping("/list")
    public Result<PageResult<OrderVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer orderStatus,
            @RequestParam(required = false) String orderNo) {
        AuthUtil.checkAdmin();
        return Result.success(orderService.adminList(pageNum, pageSize, orderStatus, orderNo));
    }

    /**
     * 管理员导出全量订单 Excel：默认导出全部，可按订单状态、订单号筛选。
     */
    @GetMapping("/export")
    public void export(
            @RequestParam(required = false) Integer orderStatus,
            @RequestParam(required = false) String orderNo,
            HttpServletResponse response) {
        AuthUtil.checkAdmin();
        List<OrderExportVO> rows = orderService.adminExportList(orderStatus, orderNo);
        ExcelExportUtil.write(response, "订单列表", "订单数据", OrderExportVO.class, rows);
    }
}
