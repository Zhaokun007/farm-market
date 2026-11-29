package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class MessageAddDTO {

    @NotNull(message = "商品id不能为空")
    private Integer goodsId;

    @NotBlank(message = "留言内容不能为空")
    @Size(max = 500, message = "留言内容最长500个字符")
    private String content;
}
