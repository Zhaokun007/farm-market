package com.example.farm.controller;

import com.example.farm.common.PageResult;
import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.dto.OrderCreateDTO;
import com.example.farm.dto.OrderSendDTO;
import com.example.farm.service.OrderService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.utils.ExcelExportUtil;
import com.example.farm.vo.OrderExportVO;
import com.example.farm.vo.OrderVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Resource
    private OrderService orderService;

    // ==================== 买家接口 ====================
    /** 买家下单：按购物车行拆单并返回本次创建的订单。 */
    @PostMapping("/create")
    public Result<List<OrderVO>> create(@RequestBody @Valid OrderCreateDTO dto) {
        AuthUtil.checkBuyer();
        return Result.success(orderService.createOrder(LoginUserContext.getUserId(), dto));
    }

    /** 买家付款：待付款转为待发货。 */
    @PutMapping("/pay/{id}")
    public Result<Void> pay(@PathVariable Integer id) {
        AuthUtil.checkBuyer();
        orderService.payOrder(id, LoginUserContext.getUserId());
        return Result.success();
    }

    /** 买家确认收货：已发货转为已完成。 */
    @PutMapping("/receive/{id}")
    public Result<Void> receive(@PathVariable Integer id) {
        AuthUtil.checkBuyer();
        orderService.receiveOrder(id, LoginUserContext.getUserId());
        return Result.success();
    }

    /** 买家取消待付款订单，并回补库存与销量。 */
    @PutMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable Integer id) {
        AuthUtil.checkBuyer();
        orderService.cancelOrder(id, LoginUserContext.getUserId());
        return Result.success();
    }

    @GetMapping("/buyer/list")
    public Result<PageResult<OrderVO>> buyerList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer orderStatus) {
        AuthUtil.checkBuyer();
        return Result.success(orderService.buyerList(
                LoginUserContext.getUserId(), pageNum, pageSize, orderStatus));
    }

    // ==================== 农户接口 ====================
    /** 农户发货：填写物流单号，待发货转为已发货。 */
    @PutMapping("/send")
    public Result<Void> send(@RequestBody @Valid OrderSendDTO dto) {
        AuthUtil.checkFarmer();
        orderService.sendOrder(dto, LoginUserContext.getUserId());
        return Result.success();
    }

    @GetMapping("/farmer/list")
    public Result<PageResult<OrderVO>> farmerList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer orderStatus) {
        AuthUtil.checkFarmer();
        return Result.success(orderService.farmerList(
                LoginUserContext.getUserId(), pageNum, pageSize, orderStatus));
    }

    /**
     * 农户导出自己订单 Excel：只导出当前登录农户的订单，不能导出其他农户。
     */
    @GetMapping("/farmer/export")
    public void farmerExport(HttpServletResponse response) {
        AuthUtil.checkFarmer();
        List<OrderExportVO> rows = orderService.farmerExportList(LoginUserContext.getUserId());
        ExcelExportUtil.write(response, "农户订单", "订单数据", OrderExportVO.class, rows);
    }

    // ==================== 登录用户通用详情（Service 内按角色校验归属） ====================
    /** 订单详情：买家、农户、管理员按归属查看。 */
    @GetMapping("/detail/{id}")
    public Result<OrderVO> detail(@PathVariable Integer id) {
        AuthUtil.checkLogin();
        return Result.success(orderService.getDetail(
                id, LoginUserContext.getUserId(), LoginUserContext.getRole()));
    }
}
