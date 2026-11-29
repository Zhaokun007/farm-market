package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class OrderSendDTO {

    @NotNull(message = "订单id不能为空")
    private Integer orderId;

    @NotBlank(message = "物流单号不能为空")
    @Size(max = 50, message = "物流单号最长50个字符")
    private String logisticsNo;
}
