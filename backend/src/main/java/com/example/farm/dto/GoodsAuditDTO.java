package com.example.farm.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class GoodsAuditDTO {

    @NotNull(message = "商品id不能为空")
    private Integer goodsId;

    @NotNull(message = "审核状态不能为空")
    private Integer auditStatus;

    @Size(max = 200, message = "驳回理由最长200个字符")
    private String rejectReason;
}
