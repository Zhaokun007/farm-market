package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("goods")
public class Goods {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer categoryId;

    private Integer farmerId;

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

    @TableLogic
    private Integer isDelete;

    private LocalDate plantTime;

    private String traceInfo;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
