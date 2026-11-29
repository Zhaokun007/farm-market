package com.example.farm.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 阶段2启动自检 Mapper：确认 @MapperScan 生效、MyBatis 能正常执行 SQL。
 *
 * <p>业务 Mapper 从阶段4起按模块添加，本接口不承载业务查询。</p>
 */
@Mapper
public interface SystemMapper {

    /**
     * 统计分类数量，用于启动时确认 farm_market 可查询。
     */
    @Select("SELECT COUNT(*) FROM category")
    int countCategories();
}
