package com.example.farm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.common.ResultCode;
import com.example.farm.dto.BannerDTO;
import com.example.farm.entity.Banner;
import com.example.farm.entity.Goods;
import com.example.farm.mapper.BannerMapper;
import com.example.farm.mapper.GoodsMapper;
import com.example.farm.service.BannerService;
import com.example.farm.vo.BannerVO;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class BannerServiceImpl extends ServiceImpl<BannerMapper, Banner> implements BannerService {

    @Resource
    private GoodsMapper goodsMapper;

    /** 前台列表：只返回启用中的轮播图，按 sort 升序。 */
    @Override
    public List<BannerVO> publicList() {
        return toVOList(baseMapper.selectList(new LambdaQueryWrapper<Banner>()
                .eq(Banner::getStatus, 1)
                .orderByAsc(Banner::getSort)
                .orderByDesc(Banner::getId)));
    }

    /** 管理员列表：包含禁用中的轮播图。 */
    @Override
    public List<BannerVO> adminList() {
        return toVOList(baseMapper.selectList(new LambdaQueryWrapper<Banner>()
                .orderByAsc(Banner::getSort)
                .orderByDesc(Banner::getId)));
    }

    /** 新增轮播图。 */
    @Override
    public void add(BannerDTO dto) {
        checkLinkGoods(dto.getLinkGoodsId());
        Banner banner = new Banner();
        applyDto(banner, dto);
        baseMapper.insert(banner);
    }

    /** 修改轮播图。 */
    @Override
    public void update(Integer id, BannerDTO dto) {
        Banner banner = getExisting(id);
        checkLinkGoods(dto.getLinkGoodsId());
        applyDto(banner, dto);
        baseMapper.updateById(banner);
    }

    /** 删除轮播图。 */
    @Override
    public void delete(Integer id) {
        getExisting(id);
        baseMapper.deleteById(id);
    }

    /** 启用或禁用轮播图，状态只能是 0 或 1。 */
    @Override
    public void updateStatus(Integer id, Integer status) {
        if (!Objects.equals(status, 0) && !Objects.equals(status, 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "状态只能是0或1");
        }
        Banner banner = getExisting(id);
        banner.setStatus(status);
        baseMapper.updateById(banner);
    }

    /** 按 id 查询轮播图，不存在时抛 404。 */
    private Banner getExisting(Integer id) {
        Banner banner = baseMapper.selectById(id);
        if (banner == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "轮播图不存在");
        }
        return banner;
    }

    /** 把 DTO 字段写入轮播图实体，空标题和描述按 null 保存。 */
    private void applyDto(Banner banner, BannerDTO dto) {
        banner.setTitle(StrUtil.trimToNull(dto.getTitle()));
        banner.setDescription(StrUtil.trimToNull(dto.getDescription()));
        banner.setImageUrl(StrUtil.trim(dto.getImageUrl()));
        banner.setLinkGoodsId(dto.getLinkGoodsId());
        banner.setSort(dto.getSort() == null ? 0 : dto.getSort());
        banner.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
    }

    /**
     * 轮播图点击要能打开商品详情，只允许关联公开可见的商品。
     */
    private void checkLinkGoods(Integer linkGoodsId) {
        if (linkGoodsId == null) {
            return;
        }
        Goods goods = goodsMapper.selectById(linkGoodsId);
        if (goods == null
                || Integer.valueOf(1).equals(goods.getIsDelete())
                || !Integer.valueOf(1).equals(goods.getAuditStatus())
                || !Integer.valueOf(1).equals(goods.getIsSale())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "跳转商品不存在或未上架");
        }
    }

    /** 批量把轮播图实体转换为 VO。 */
    private List<BannerVO> toVOList(List<Banner> banners) {
        return banners.stream().map(this::toVO).collect(Collectors.toList());
    }

    /** 轮播图实体转 VO，并带出关联商品名。 */
    private BannerVO toVO(Banner banner) {
        BannerVO vo = new BannerVO();
        vo.setId(banner.getId());
        vo.setTitle(banner.getTitle());
        vo.setDescription(banner.getDescription());
        vo.setImageUrl(banner.getImageUrl());
        vo.setLinkGoodsId(banner.getLinkGoodsId());
        vo.setSort(banner.getSort());
        vo.setStatus(banner.getStatus());
        vo.setCreateTime(banner.getCreateTime());
        vo.setUpdateTime(banner.getUpdateTime());
        if (banner.getLinkGoodsId() != null) {
            Goods goods = goodsMapper.selectById(banner.getLinkGoodsId());
            if (goods != null && !Integer.valueOf(1).equals(goods.getIsDelete())) {
                vo.setLinkGoodsName(goods.getGoodsName());
            }
        }
        return vo;
    }
}
