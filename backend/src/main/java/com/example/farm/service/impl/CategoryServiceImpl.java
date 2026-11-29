package com.example.farm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.dto.CategoryDTO;
import com.example.farm.entity.Category;
import com.example.farm.mapper.CategoryMapper;
import com.example.farm.service.CategoryService;
import com.example.farm.vo.CategoryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    // ==================== 公开列表 ====================
    /** 公开分类列表，按 sort、id 升序。 */
    @Override
    public List<CategoryVO> publicList() {
        List<Category> list = baseMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .orderByAsc(Category::getSort)
                        .orderByAsc(Category::getId));
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    // ==================== 管理员列表 ====================
    /** 管理员分类列表，带每个分类下的商品数量。 */
    @Override
    public List<CategoryVO> adminList() {
        return baseMapper.selectAdminList();
    }

    // ==================== 新增 ====================
    /** 新增分类，校验名称非空且不重复。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(CategoryDTO dto) {
        String name = StrUtil.trim(dto.getCategoryName());
        checkNameDuplicate(name, null);

        Category category = new Category();
        category.setCategoryName(name);
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        baseMapper.insert(category);
    }

    // ==================== 修改 ====================
    /** 修改分类，校验存在性与名称不重复。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Integer id, CategoryDTO dto) {
        Category exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException("分类不存在");
        }

        String name = StrUtil.trim(dto.getCategoryName());
        checkNameDuplicate(name, id);

        Category update = new Category();
        update.setId(id);
        update.setCategoryName(name);
        update.setSort(dto.getSort() == null ? 0 : dto.getSort());
        baseMapper.updateById(update);
    }

    // ==================== 删除 ====================
    /** 删除分类，分类下存在未删除商品时拒绝。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Integer id) {
        Category exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException("分类不存在");
        }

        Long goodsCount = baseMapper.countGoodsByCategoryId(id);
        if (goodsCount != null && goodsCount > 0) {
            throw new BusinessException("该分类下还有 " + goodsCount + " 个商品，不能删除");
        }

        baseMapper.deleteById(id);
    }

    // ==================== 工具：名称查重 ====================
    /**
     * @param name      待校验名称
     * @param excludeId 修改时排除自己的 id，新增传 null
     */
    private void checkNameDuplicate(String name, Integer excludeId) {
        if (StrUtil.isBlank(name)) {
            throw new BusinessException("分类名称不能为空");
        }
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<Category>()
                .eq(Category::getCategoryName, name);
        if (excludeId != null) {
            wrapper.ne(Category::getId, excludeId);
        }
        Long count = baseMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException("分类名称已存在");
        }
    }

    // ==================== 工具：Entity 转 VO ====================
    /** 分类实体转 VO。 */
    private CategoryVO toVO(Category category) {
        CategoryVO vo = new CategoryVO();
        BeanUtil.copyProperties(category, vo);
        return vo;
    }
}
