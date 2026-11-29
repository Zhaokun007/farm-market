package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class AfterSaleApplyDTO {

    @NotNull(message = "订单id不能为空")
    private Integer orderId;

    @NotBlank(message = "请选择售后类型")
    @Pattern(regexp = "REFUND|RETURN|OTHER", message = "售后类型不合法")
    private String type;

    @NotBlank(message = "请填写售后原因")
    @Size(max = 200, message = "售后原因最长200个字符")
    private String reason;
}
