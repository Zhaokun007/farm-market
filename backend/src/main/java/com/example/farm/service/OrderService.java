package com.example.farm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.farm.common.PageResult;
import com.example.farm.dto.OrderCreateDTO;
import com.example.farm.dto.OrderSendDTO;
import com.example.farm.entity.Order;
import com.example.farm.vo.OrderExportVO;
import com.example.farm.vo.OrderVO;

import java.util.List;

public interface OrderService extends IService<Order> {

    /** 创建订单：按农户拆单、扣减库存并返回本次创建的订单。 */
    List<OrderVO> createOrder(Integer buyerId, OrderCreateDTO dto);

    /** 买家订单分页列表。 */
    PageResult<OrderVO> buyerList(Integer buyerId, Integer pageNum, Integer pageSize, Integer orderStatus);

    /** 农户订单分页列表。 */
    PageResult<OrderVO> farmerList(Integer farmerId, Integer pageNum, Integer pageSize, Integer orderStatus);

    /** 管理员订单分页列表。 */
    PageResult<OrderVO> adminList(Integer pageNum, Integer pageSize, Integer orderStatus, String orderNo);

    /** 订单详情：按当前角色校验归属。 */
    OrderVO getDetail(Integer orderId, Integer userId, String role);

    /**
     * 管理员订单导出数据（不分页，最多 5000 条，可按状态和订单号筛选）。
     */
    List<OrderExportVO> adminExportList(Integer orderStatus, String orderNo);

    /**
     * 农户订单导出数据（只导出当前农户自己的订单，最多 5000 条）。
     */
    List<OrderExportVO> farmerExportList(Integer farmerId);

    /** 买家付款。 */
    void payOrder(Integer orderId, Integer buyerId);

    /** 农户发货。 */
    void sendOrder(OrderSendDTO dto, Integer farmerId);

    /** 买家确认收货。 */
    void receiveOrder(Integer orderId, Integer buyerId);

    /** 买家取消待付款订单并回补库存。 */
    void cancelOrder(Integer orderId, Integer buyerId);
}
