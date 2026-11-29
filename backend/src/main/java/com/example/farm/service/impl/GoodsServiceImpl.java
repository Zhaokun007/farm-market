package com.example.farm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.common.PageResult;
import com.example.farm.common.ResultCode;
import com.example.farm.dto.GoodsAuditDTO;
import com.example.farm.dto.GoodsDTO;
import com.example.farm.entity.Goods;
import com.example.farm.mapper.GoodsMapper;
import com.example.farm.service.CategoryService;
import com.example.farm.service.GoodsService;
import com.example.farm.vo.GoodsVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Service
public class GoodsServiceImpl extends ServiceImpl<GoodsMapper, Goods> implements GoodsService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String DEFAULT_UNIT = "份";

    /**
     * 单位白名单：与阶段5 README 的下拉选项保持一致。
     */
    private static final Set<String> ALLOWED_UNITS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("斤", "公斤", "箱", "袋", "份", "个")));

    @Resource
    private CategoryService categoryService;

    // ==================== 农户：新增 ====================
    /** 农户发布商品：校验分类和单位后写入，初始为待审核。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void farmerAdd(GoodsDTO dto, Integer farmerId) {
        checkCategory(dto.getCategoryId());
        checkUnit(dto.getUnit());

        Goods goods = new Goods();
        copyDtoToEntity(dto, goods);
        goods.setFarmerId(farmerId);
        goods.setAuditStatus(0);
        goods.setIsSale(1);
        goods.setSales(0);
        goods.setIsDelete(0);
        baseMapper.insert(goods);
    }

    // ==================== 农户：修改（重新审核） ====================
    /** 农户修改商品：只能改自己的，修改后重置为待审核。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void farmerUpdate(Integer id, GoodsDTO dto, Integer farmerId) {
        Goods exist = getOwnGoods(id, farmerId);
        checkCategory(dto.getCategoryId());
        checkUnit(dto.getUnit());

        LambdaUpdateWrapper<Goods> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Goods::getId, exist.getId())
                .set(Goods::getCategoryId, dto.getCategoryId())
                .set(Goods::getGoodsName, dto.getGoodsName())
                .set(Goods::getPrice, dto.getPrice())
                .set(Goods::getUnit, dto.getUnit())
                .set(Goods::getStock, dto.getStock())
                .set(Goods::getOrigin, dto.getOrigin())
                .set(Goods::getIntro, dto.getIntro())
                .set(Goods::getImageUrl, dto.getImageUrl())
                .set(Goods::getPlantTime, dto.getPlantTime())
                .set(Goods::getTraceInfo, dto.getTraceInfo())
                .set(Goods::getAuditStatus, 0)
                .set(Goods::getRejectReason, null)
                .set(Goods::getAuditTime, null)
                .set(Goods::getAuditUserId, null);
        baseMapper.update(null, wrapper);
    }

    // ==================== 农户：上下架 ====================
    /** 农户上架或下架商品，状态只能是 0 或 1。 */
    @Override
    public void farmerSale(Integer id, Integer isSale, Integer farmerId) {
        if (isSale == null || (isSale != 0 && isSale != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "上下架状态只能是0或1");
        }
        Goods exist = getOwnGoods(id, farmerId);

        Goods update = new Goods();
        update.setId(exist.getId());
        update.setIsSale(isSale);
        baseMapper.updateById(update);
    }

    // ==================== 农户：删除（逻辑删除） ====================
    /** 农户逻辑删除自己的商品。 */
    @Override
    public void farmerDelete(Integer id, Integer farmerId) {
        Goods exist = getOwnGoods(id, farmerId);
        baseMapper.deleteById(exist.getId());
    }

    // ==================== 农户：我的商品列表 ====================
    @Override
    public PageResult<GoodsVO> farmerList(Integer pageNum, Integer pageSize, Integer farmerId,
                                          Integer auditStatus, String keyword) {
        checkAuditStatusFilter(auditStatus);
        Page<GoodsVO> page = new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
        IPage<GoodsVO> result = baseMapper.selectGoodsPage(page, auditStatus, null,
                null, farmerId, escapeLike(keyword), "latest");
        return new PageResult<>(result.getTotal(), result.getRecords());
    }

    // ==================== 农户：我的商品详情 ====================
    /** 农户查看自己的商品详情，校验归属。 */
    @Override
    public GoodsVO farmerDetail(Integer id, Integer farmerId) {
        GoodsVO vo = baseMapper.selectGoodsDetail(id);
        if (vo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        if (!Objects.equals(farmerId, vo.getFarmerId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return vo;
    }

    // ==================== 公开：商品列表 ====================
    @Override
    public PageResult<GoodsVO> publicList(Integer pageNum, Integer pageSize,
                                          Integer categoryId, String keyword, String sortBy) {
        Page<GoodsVO> page = new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
        IPage<GoodsVO> result = baseMapper.selectGoodsPage(page, 1, 1,
                categoryId, null, escapeLike(keyword), sortBy);
        for (GoodsVO vo : result.getRecords()) {
            hideAdminAuditFields(vo);
        }
        return new PageResult<>(result.getTotal(), result.getRecords());
    }

    // ==================== 公开：商品详情 ====================
    /** 公开详情：仅审核通过且上架可见，并隐藏审核管理员信息。 */
    @Override
    public GoodsVO publicDetail(Integer id) {
        GoodsVO vo = baseMapper.selectGoodsDetail(id);
        if (vo == null
                || !Integer.valueOf(1).equals(vo.getAuditStatus())
                || !Integer.valueOf(1).equals(vo.getIsSale())) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在或已下架");
        }
        hideAdminAuditFields(vo);
        return vo;
    }

    // ==================== 管理员：商品列表 ====================
    @Override
    public PageResult<GoodsVO> adminList(Integer pageNum, Integer pageSize,
                                         Integer auditStatus, String keyword) {
        checkAuditStatusFilter(auditStatus);
        Page<GoodsVO> page = new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
        IPage<GoodsVO> result = baseMapper.selectGoodsPage(page, auditStatus, null,
                null, null, escapeLike(keyword), "latest");
        return new PageResult<>(result.getTotal(), result.getRecords());
    }

    // ==================== 管理员：审核 ====================
    /** 管理员审核：只处理待审核商品，驳回必须填理由。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(GoodsAuditDTO dto, Integer adminId) {
        Integer auditStatus = dto.getAuditStatus();
        if (!Integer.valueOf(1).equals(auditStatus) && !Integer.valueOf(2).equals(auditStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "审核状态只能是1通过或2驳回");
        }
        if (auditStatus == 2 && StrUtil.isBlank(dto.getRejectReason())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "驳回时必须填写驳回理由");
        }

        Goods goods = baseMapper.selectById(dto.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        if (!Integer.valueOf(0).equals(goods.getAuditStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该商品已审核，请勿重复操作");
        }

        LambdaUpdateWrapper<Goods> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Goods::getId, goods.getId())
                .eq(Goods::getAuditStatus, 0)
                .set(Goods::getAuditStatus, auditStatus)
                .set(Goods::getAuditTime, LocalDateTime.now())
                .set(Goods::getAuditUserId, adminId)
                .set(Goods::getRejectReason, auditStatus == 2 ? StrUtil.trim(dto.getRejectReason()) : null);
        int rows = baseMapper.update(null, wrapper);
        if (rows == 0) {
            // 并发情况下已经被其他管理员审核
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该商品已审核，请勿重复操作");
        }
    }

    // ==================== 工具 ====================
    /** 查询商品并校验农户归属，不存在抛 404、非本人抛 403。 */
    private Goods getOwnGoods(Integer id, Integer farmerId) {
        Goods goods = baseMapper.selectById(id);
        if (goods == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "商品不存在");
        }
        if (!Objects.equals(farmerId, goods.getFarmerId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return goods;
    }

    /** 校验分类存在。 */
    private void checkCategory(Integer categoryId) {
        if (categoryId == null || categoryService.getById(categoryId) == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "分类不存在");
        }
    }

    /** 校验计量单位在白名单内。 */
    private void checkUnit(String unit) {
        String value = StrUtil.trim(unit);
        if (StrUtil.isEmpty(value)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "单位不能为空");
        }
        if (!ALLOWED_UNITS.contains(value)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "计量单位只能是斤、公斤、箱、袋、份、个");
        }
    }

    /** 校验审核状态筛选值只能是 0、1 或 2。 */
    private void checkAuditStatusFilter(Integer auditStatus) {
        if (auditStatus != null && auditStatus != 0 && auditStatus != 1 && auditStatus != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "审核状态只能是0、1或2");
        }
    }

    /** 页码兜底：小于 1 时按第 1 页。 */
    private int normalizePageNum(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    /** 每页条数兜底：默认 10，最大 100。 */
    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    /**
     * LIKE 转义：用 ! 作为转义符，避免用户输入 % / _ 变成通配符。
     */
    private String escapeLike(String keyword) {
        String value = StrUtil.trim(keyword);
        if (StrUtil.isEmpty(value)) {
            return null;
        }
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    /**
     * 公开接口不返回审核管理员 id 和审核时间；审核状态/驳回理由仍保留（可见商品为 1/null）。
     */
    private void hideAdminAuditFields(GoodsVO vo) {
        vo.setAuditTime(null);
        vo.setAuditUserId(null);
    }

    /** 把 DTO 中可编辑字段拷贝到商品实体。 */
    private void copyDtoToEntity(GoodsDTO dto, Goods goods) {
        goods.setCategoryId(dto.getCategoryId());
        goods.setGoodsName(dto.getGoodsName());
        goods.setPrice(dto.getPrice());
        goods.setUnit(StrUtil.trim(dto.getUnit()));
        goods.setStock(dto.getStock());
        goods.setOrigin(dto.getOrigin());
        goods.setIntro(dto.getIntro());
        goods.setImageUrl(dto.getImageUrl());
        goods.setPlantTime(dto.getPlantTime());
        goods.setTraceInfo(dto.getTraceInfo());
    }
}
