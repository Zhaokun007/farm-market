package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("cart")
public class Cart {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer buyerId;

    private Integer goodsId;

    private Integer num;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
