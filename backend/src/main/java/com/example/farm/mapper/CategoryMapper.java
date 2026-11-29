package com.example.farm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.farm.entity.Category;
import com.example.farm.vo.CategoryVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CategoryMapper extends BaseMapper<Category> {

    /**
     * 统计某分类下未删除的商品数量
     */
    @Select("SELECT COUNT(*) FROM goods WHERE category_id = #{categoryId} AND is_delete = 0")
    Long countGoodsByCategoryId(@Param("categoryId") Integer categoryId);

    /**
     * 管理员分类列表：带每个分类下的商品数量，按 sort 升序
     */
    @Select("SELECT c.id, c.category_name, c.sort, c.create_time, c.update_time, " +
            "(SELECT COUNT(*) FROM goods g WHERE g.category_id = c.id AND g.is_delete = 0) AS goods_count " +
            "FROM category c ORDER BY c.sort ASC, c.id ASC")
    List<CategoryVO> selectAdminList();
}
