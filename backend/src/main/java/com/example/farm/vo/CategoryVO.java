package com.example.farm.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CategoryVO {
    private Integer id;
    private String categoryName;
    private Integer sort;
    private Long goodsCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
