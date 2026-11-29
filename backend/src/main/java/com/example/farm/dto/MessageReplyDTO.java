package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class MessageReplyDTO {

    @NotNull(message = "留言id不能为空")
    private Integer messageId;

    @NotBlank(message = "回复内容不能为空")
    @Size(max = 500, message = "回复内容最长500个字符")
    private String replyContent;
}
