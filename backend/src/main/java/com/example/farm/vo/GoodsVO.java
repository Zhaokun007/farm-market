package com.example.farm.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class GoodsVO {
    private Integer id;
    private Integer categoryId;
    private String categoryName;
    private Integer farmerId;
    private String farmerName;
    private String goodsName;
    private BigDecimal price;
    private String unit;
    private Integer stock;
    private String origin;
    private String intro;
    private String imageUrl;
    private Integer auditStatus;
    private String rejectReason;
    private LocalDateTime auditTime;
    private Integer auditUserId;
    private Integer isSale;
    private Integer sales;
    private LocalDate plantTime;
    private String traceInfo;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
