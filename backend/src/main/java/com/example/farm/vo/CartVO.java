package com.example.farm.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CartVO {
    private Integer id; // cart_id
    private Integer goodsId;
    private Integer num;

    private String goodsName;
    private String imageUrl;
    // 产地：下单时写入 order_item.origin 快照
    private String origin;
    private BigDecimal price;
    private String unit;
    private Integer stock;

    private Integer farmerId;
    private String farmerName;

    // 实时状态：0待审核 1通过 2驳回
    private Integer auditStatus;
    // 实时状态：1上架 0下架
    private Integer isSale;
    // 实时状态：0正常 1已删除
    private Integer isDelete;

    // 加入购物车时间
    private LocalDateTime createTime;

    /**
     * 辅助前端判断：该商品当前是否允许结算。
     * 商品行被物理删除（LEFT JOIN 全为 null）时同样返回 false，不抛空指针。
     */
    public boolean isValid() {
        return Integer.valueOf(0).equals(isDelete)
                && Integer.valueOf(1).equals(auditStatus)
                && Integer.valueOf(1).equals(isSale)
                && stock != null && num != null && stock >= num;
    }
}
