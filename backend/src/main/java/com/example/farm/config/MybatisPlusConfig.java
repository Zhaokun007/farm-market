package com.example.farm.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置：注册分页插件，并统一指定 Mapper 扫描包。
 *
 * <p>后续如果增加其他内部拦截器，分页插件应放在最后，避免 COUNT SQL 被其他插件改写后不准确。</p>
 */
@Configuration
@MapperScan("com.example.farm.mapper")
public class MybatisPlusConfig {

    /** 注册 MyBatis-Plus 分页拦截器（MySQL 方言）。 */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
