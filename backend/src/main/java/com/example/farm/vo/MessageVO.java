package com.example.farm.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageVO {

    private Integer id;

    private Integer goodsId;

    private String goodsName;

    private Integer userId;

    /**
     * 留言人昵称：优先取 user.name，为空时回退 username。
     */
    private String userName;

    private String userAvatar;

    private String content;

    private String replyContent;

    private LocalDateTime replyTime;

    /**
     * 0 正常、1 隐藏；公开列表固定为 0。
     */
    private Integer status;

    private LocalDateTime createTime;
}
