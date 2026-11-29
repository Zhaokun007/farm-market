package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 首页轮播图：管理员维护，前台只展示启用状态。
 */
@Data
@TableName("banner")
public class Banner {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private String title;

    /**
     * 轮播图副标题/推荐文案，展示在标题下方。
     */
    private String description;

    private String imageUrl;

    /**
     * 点击轮播图跳转的商品 id，可空；为空时前台滚动到商品区。
     */
    private Integer linkGoodsId;

    /**
     * 排序，越小越靠前。
     */
    private Integer sort;

    /**
     * 1 启用、0 禁用。
     */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
