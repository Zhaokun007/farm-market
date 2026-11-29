package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

@Data
public class OrderCreateDTO {

    @NotEmpty(message = "请选择要结算的商品")
    @Size(max = 200, message = "一次最多结算 200 件商品")
    private List<Integer> cartIds;

    @NotNull(message = "请选择收货地址")
    private Integer addressId;

    @Size(max = 200, message = "备注最长200个字符")
    private String remark;
}
