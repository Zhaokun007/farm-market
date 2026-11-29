package com.example.farm.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 开发期跨域配置：允许浏览器直接访问后端接口。
 *
 * <p>使用 addAllowedOriginPattern("*") 而不是 addAllowedOrigin("*")，避免
 * allowCredentials(true) 时 Spring 拒绝通配来源。生产环境应收紧来源。</p>
 */
@Configuration
public class CorsConfig {

    /** 开发期 CORS 过滤器：允许任意来源、请求头和方法，并允许携带凭证。 */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("*");
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
