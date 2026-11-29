package com.example.farm.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 启动时确保本地上传目录存在且可写。
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class StorageConfig {

    private final UploadProperties uploadProperties;

    /** 启动时创建上传目录并检查可写，不可写直接启动失败。 */
    @PostConstruct
    public void initUploadDirectory() throws IOException {
        Path uploadPath = Paths.get(uploadProperties.getUploadPath()).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);
        if (!Files.isDirectory(uploadPath) || !Files.isWritable(uploadPath)) {
            throw new IllegalStateException("上传目录不可写: " + uploadPath);
        }
        log.info("上传目录已就绪: {}", uploadPath);
    }
}
