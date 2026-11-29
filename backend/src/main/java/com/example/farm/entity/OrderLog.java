package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单状态流转日志：只追加，不更新、不删除。
 */
@Data
@TableName("order_log")
public class OrderLog {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer orderId;

    private String orderNo;

    private Integer fromStatus;

    private Integer toStatus;

    private Integer operatorId;

    private String operatorRole;

    private String remark;

    private LocalDateTime createTime;
}
