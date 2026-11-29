package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 买家收货地址；下单时把地址内容复制到 orders 快照字段。
 */
@Data
@TableName("address")
public class Address {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer userId;

    private String receiverName;

    private String receiverPhone;

    private String province;

    private String city;

    private String district;

    private String detail;

    /**
     * 1 默认地址，0 非默认；同一买家最多一个默认地址，由 Service 保证。
     */
    private Integer isDefault;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
