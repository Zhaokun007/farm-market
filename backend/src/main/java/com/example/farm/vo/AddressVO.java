package com.example.farm.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AddressVO {

    private Integer id;

    private String receiverName;

    private String receiverPhone;

    private String province;

    private String city;

    private String district;

    private String detail;

    private Integer isDefault;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
