package com.example.farm.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItemVO {

    private Integer goodsId;

    private String goodsName;

    private String goodsImage;

    private String unit;

    private String origin;

    private Integer num;

    private BigDecimal singlePrice;
}
