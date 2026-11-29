package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class GoodsDTO {

    @NotNull(message = "请选择分类")
    private Integer categoryId;

    @NotBlank(message = "商品名称不能为空")
    @Size(max = 100, message = "商品名称最长100个字符")
    private String goodsName;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    @Digits(integer = 8, fraction = 2, message = "价格最多8位整数2位小数")
    private BigDecimal price;

    @NotBlank(message = "单位不能为空")
    @Size(max = 20, message = "单位最长20个字符")
    private String unit;

    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能小于0")
    private Integer stock;

    @Size(max = 100, message = "产地最长100个字符")
    private String origin;

    private String intro;

    @NotBlank(message = "请上传商品主图")
    @Size(max = 255, message = "图片地址最长255个字符")
    private String imageUrl;

    private LocalDate plantTime;

    @Size(max = 500, message = "溯源信息最长500个字符")
    private String traceInfo;
}
