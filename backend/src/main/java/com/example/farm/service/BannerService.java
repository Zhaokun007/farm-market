package com.example.farm.service;

import com.example.farm.dto.BannerDTO;
import com.example.farm.vo.BannerVO;

import java.util.List;

public interface BannerService {

    /**
     * 前台公开列表：只返回启用中的轮播图。
     */
    List<BannerVO> publicList();

    /**
     * 管理员列表：包含禁用中的轮播图。
     */
    List<BannerVO> adminList();

    /** 新增轮播图；关联商品必须公开可见。 */
    void add(BannerDTO dto);

    /** 修改轮播图。 */
    void update(Integer id, BannerDTO dto);

    /** 删除轮播图。 */
    void delete(Integer id);

    /** 启用或禁用轮播图，状态只能是 0 或 1。 */
    void updateStatus(Integer id, Integer status);
}
