package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class AddressDTO {

    @NotBlank(message = "收货人不能为空")
    @Size(max = 50, message = "收货人最长50个字符")
    private String receiverName;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String receiverPhone;

    @Size(max = 50, message = "省最长50个字符")
    private String province;

    @Size(max = 50, message = "市最长50个字符")
    private String city;

    @Size(max = 50, message = "区/县最长50个字符")
    private String district;

    @NotBlank(message = "详细地址不能为空")
    @Size(max = 200, message = "详细地址最长200个字符")
    private String detail;

    @Min(value = 0, message = "默认地址只能是0或1")
    @Max(value = 1, message = "默认地址只能是0或1")
    private Integer isDefault;
}
