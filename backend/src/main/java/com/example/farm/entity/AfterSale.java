package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单售后申请：买家对已付款/已发货/已完成订单发起，当前为最小可用版本。
 */
@Data
@TableName("after_sale")
public class AfterSale {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer orderId;

    private String orderNo;

    private Integer buyerId;

    private Integer farmerId;

    /**
     * REFUND 仅退款 / RETURN 退货退款 / OTHER 其他问题
     */
    private String type;

    private String reason;

    /**
     * 0 待处理、1 已处理、2 已拒绝
     */
    private Integer status;

    private String handleRemark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
