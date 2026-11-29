package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class BannerDTO {

    @Size(max = 100, message = "标题最长100个字符")
    private String title;

    @Size(max = 255, message = "副标题最长255个字符")
    private String description;

    @NotBlank(message = "请上传轮播图片")
    @Size(max = 255, message = "图片地址最长255个字符")
    private String imageUrl;

    /**
     * 跳转商品 id，可空。
     */
    private Integer linkGoodsId;

    /**
     * 排序，越小越靠前；不传默认 0。
     */
    @Min(value = 0, message = "排序不能小于0")
    private Integer sort;

    /**
     * 1 启用、0 禁用；不传默认 1。
     */
    @Min(value = 0, message = "状态只能是0或1")
    @Max(value = 1, message = "状态只能是0或1")
    private Integer status;
}
