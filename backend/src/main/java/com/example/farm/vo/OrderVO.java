package com.example.farm.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderVO {

    private Integer id;

    private String orderNo;

    private Integer buyerId;

    private Integer farmerId;

    private String farmerName;

    private BigDecimal totalPrice;

    /**
     * 0 待付款、1 待发货、2 已发货、3 已完成、4 已取消
     */
    private Integer orderStatus;

    private String receiverName;

    private String receiverPhone;

    private String address;

    private String remark;

    private String logisticsNo;

    private LocalDateTime createTime;

    private LocalDateTime payTime;

    private LocalDateTime sendTime;

    private LocalDateTime finishTime;

    private LocalDateTime cancelTime;

    private List<OrderItemVO> items;
}
