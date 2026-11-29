package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class CartNumDTO {

    @NotNull(message = "购物车id不能为空")
    private Integer cartId;

    @NotNull(message = "数量不能为空")
    @Min(value = 0, message = "数量不能小于0")
    private Integer num; // 允许传 0，代表删除
}
