package com.example.farm.config;

import com.example.farm.mapper.SystemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 阶段2启动自检：确认数据源可用、Mapper 扫描生效、farm_market 可查询。
 *
 * <p>只做连接与基础表自检，不承载业务逻辑；任一环节失败都会让应用启动失败，
 * 避免“服务看似起来了、实际数据库不可用”。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseStartupChecker implements ApplicationRunner {

    private final SystemMapper systemMapper;

    /** 启动后查询一次分类表，确认数据源与 Mapper 正常；失败则让应用启动失败。 */
    @Override
    public void run(ApplicationArguments args) {
        int categoryCount = systemMapper.countCategories();
        log.info("数据库连接成功，MyBatis Mapper 扫描正常: 库=farm_market, category={}", categoryCount);
    }
}
