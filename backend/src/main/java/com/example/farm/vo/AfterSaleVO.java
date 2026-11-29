package com.example.farm.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AfterSaleVO {

    private Integer id;

    private Integer orderId;

    private String orderNo;

    private String type;

    private String reason;

    /**
     * 0 待处理、1 已处理、2 已拒绝
     */
    private Integer status;

    private String handleRemark;

    private LocalDateTime createTime;
}
