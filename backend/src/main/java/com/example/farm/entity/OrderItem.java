package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单明细：保存下单时的商品名称、图片、产地、单价、单位快照。
 */
@Data
@TableName("order_item")
public class OrderItem {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer orderId;

    private Integer goodsId;

    private Integer farmerId;

    private String goodsName;

    private String goodsImage;

    private String origin;

    private Integer num;

    private BigDecimal singlePrice;

    private String unit;

    private LocalDateTime createTime;
}
