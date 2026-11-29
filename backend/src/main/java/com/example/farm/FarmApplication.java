package com.example.farm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 农村农产品线上展销平台后端启动类。
 *
 * <p>后端只有这一个 Spring Boot 工程，后续用户、分类、商品、购物车、订单、留言、
 * 统计等模块都在本工程内增量开发。</p>
 */
@SpringBootApplication
public class FarmApplication {

    /** 应用入口：启动 Spring Boot 服务。 */
    public static void main(String[] args) {
        SpringApplication.run(FarmApplication.class, args);
    }
}
