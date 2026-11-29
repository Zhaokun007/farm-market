package com.example.farm.service;

import com.example.farm.dto.AfterSaleApplyDTO;
import com.example.farm.dto.AfterSaleHandleDTO;
import com.example.farm.vo.AfterSaleVO;

import java.util.List;

public interface AfterSaleService {

    /**
     * 买家对订单发起售后申请。
     */
    void apply(Integer buyerId, AfterSaleApplyDTO dto);

    /**
     * 买家查看自己的售后记录。
     */
    List<AfterSaleVO> buyerList(Integer buyerId);

    /**
     * 农户查看自己订单的售后申请。
     */
    List<AfterSaleVO> farmerList(Integer farmerId, Integer status);

    /**
     * 管理员查看全部售后申请。
     */
    List<AfterSaleVO> adminList(Integer status);

    /**
     * 农户或管理员处理售后：1 通过 / 2 拒绝，拒绝时必须填写处理说明。
     */
    void handle(String role, Integer userId, AfterSaleHandleDTO dto);
}
