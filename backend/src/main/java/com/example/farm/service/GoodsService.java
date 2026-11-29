package com.example.farm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.farm.common.PageResult;
import com.example.farm.dto.GoodsAuditDTO;
import com.example.farm.dto.GoodsDTO;
import com.example.farm.entity.Goods;
import com.example.farm.vo.GoodsVO;

public interface GoodsService extends IService<Goods> {

    /** 农户发布商品，初始状态为待审核。 */
    void farmerAdd(GoodsDTO dto, Integer farmerId);

    /** 农户修改自己的商品，修改后重新进入待审核。 */
    void farmerUpdate(Integer id, GoodsDTO dto, Integer farmerId);

    /** 农户上架或下架自己的商品。 */
    void farmerSale(Integer id, Integer isSale, Integer farmerId);

    /** 农户逻辑删除自己的商品。 */
    void farmerDelete(Integer id, Integer farmerId);

    PageResult<GoodsVO> farmerList(Integer pageNum, Integer pageSize, Integer farmerId,
                                   Integer auditStatus, String keyword);

    /** 农户查看自己的商品详情。 */
    GoodsVO farmerDetail(Integer id, Integer farmerId);

    PageResult<GoodsVO> publicList(Integer pageNum, Integer pageSize,
                                   Integer categoryId, String keyword, String sortBy);

    /** 公开商品详情，仅审核通过且上架的商品可见。 */
    GoodsVO publicDetail(Integer id);

    PageResult<GoodsVO> adminList(Integer pageNum, Integer pageSize,
                                  Integer auditStatus, String keyword);

    /** 管理员审核商品。 */
    void audit(GoodsAuditDTO dto, Integer adminId);
}
