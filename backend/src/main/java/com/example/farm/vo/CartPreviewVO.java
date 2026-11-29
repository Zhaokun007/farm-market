package com.example.farm.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class CartPreviewVO {
    // 所有商品总价
    private BigDecimal totalPrice;
    // 购买总件数
    private Integer totalNum;
    // 按农户拆分的列表
    private List<FarmerGroup> farmerGroups;

    @Data
    public static class FarmerGroup {
        private Integer farmerId;
        private String farmerName;
        private BigDecimal groupTotalPrice;
        private Integer totalNum;
        private List<CartVO> items;
    }
}
