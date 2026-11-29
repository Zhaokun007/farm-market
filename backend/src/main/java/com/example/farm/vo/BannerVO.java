package com.example.farm.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BannerVO {

    private Integer id;

    private String title;

    private String description;

    private String imageUrl;

    private Integer linkGoodsId;

    /**
     * 跳转商品名称，便于后台展示；商品不存在时为 null。
     */
    private String linkGoodsName;

    private Integer sort;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
