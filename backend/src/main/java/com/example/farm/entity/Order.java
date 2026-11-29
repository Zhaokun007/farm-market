package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单主表：一个订单只属于一个农户，买家跨农户结算时按 farmerId 拆单。
 */
@Data
@TableName("orders")
public class Order {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private String orderNo;

    private Integer buyerId;

    private Integer farmerId;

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

    private LocalDateTime updateTime;
}
