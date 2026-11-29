package com.example.farm.config;

import com.example.farm.interceptor.JwtInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${file.upload-path}")
    private String uploadPath;

    @Resource
    private JwtInterceptor jwtInterceptor;

    /** 把本地上传目录映射为 /upload/** 静态资源访问路径。 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 与 FileController 使用同一套绝对路径，避免 file.upload-path 相对路径/末尾斜杠导致 404
        String location = Paths.get(uploadPath).toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/upload/**")
                .addResourceLocations(location);
    }

    /** 注册 JWT 拦截器：/api/** 需登录，登录注册与公开查询接口放行。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/user/login",
                        "/api/user/register",
                        "/api/category/list",
                        "/api/goods/list",
                        "/api/goods/detail/**",
                        "/api/message/list/**",
                        "/api/stats/goods/ranking",
                        "/api/banner/list",
                        "/api/ai/chat",
                        "/upload/**"
                );
    }
}
