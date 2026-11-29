package com.example.farm.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 文件上传相关配置，对应 application.yml 中的 {@code file.*}。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "file")
public class UploadProperties {

    /**
     * 本地图片上传根目录，可通过环境变量 UPLOAD_PATH 覆盖。
     */
    private String uploadPath;
}
