package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class AfterSaleHandleDTO {

    @NotNull(message = "售后id不能为空")
    private Integer afterSaleId;

    /**
     * 1 已处理（通过）/ 2 已拒绝
     */
    @NotNull(message = "请选择处理结果")
    @Min(value = 1, message = "处理结果不合法")
    @Max(value = 2, message = "处理结果不合法")
    private Integer status;

    @Size(max = 200, message = "处理说明最长200个字符")
    private String handleRemark;
}
