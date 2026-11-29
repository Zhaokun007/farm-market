package com.example.farm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("message")
public class Message {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer goodsId;

    private Integer userId;

    private String content;

    private String replyContent;

    private LocalDateTime replyTime;

    /**
     * 0 正常、1 隐藏；隐藏后公开列表不可见，数据仍保留。
     */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
