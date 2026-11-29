package com.example.farm.controller;

import com.example.farm.common.BusinessException;
import com.example.farm.common.Result;
import com.example.farm.common.ResultCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class FileController {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXT = new HashSet<>(
            Arrays.asList("jpg", "jpeg", "png", "gif", "webp"));

    @Value("${file.upload-path}")
    private String uploadPath;

    /** 上传图片：校验大小、扩展名、Content-Type 与文件头，保存后返回相对访问路径。 */
    @PostMapping
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请选择要上传的文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "文件大小超过限制（最大5MB）");
        }

        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf(".") + 1).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "只支持 jpg/jpeg/png/gif/webp 格式的图片");
        }

        String contentType = file.getContentType();
        if (contentType != null
                && !contentType.equalsIgnoreCase("application/octet-stream")
                && !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "只支持 jpg/jpeg/png/gif/webp 格式的图片");
        }

        String actualType = detectImageType(file);
        String expectedType = "jpg".equals(ext) ? "jpeg" : ext;
        if (!expectedType.equals(actualType)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "文件后缀与图片内容不一致");
        }

        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        try {
            Path root = Paths.get(uploadPath).toAbsolutePath().normalize();
            Path dir = root.resolve(dateDir);
            Files.createDirectories(dir);

            Path dest = dir.resolve(fileName).normalize();
            if (!dest.startsWith(root)) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "文件路径不合法");
            }
            file.transferTo(dest.toFile());
            return Result.success("/upload/" + dateDir + "/" + fileName);
        } catch (IOException | IllegalStateException e) {
            throw new BusinessException(ResultCode.ERROR.getCode(), "文件保存失败：" + e.getMessage());
        }
    }

    /**
     * 读取文件头判断真实图片类型，防止把 txt 改名成图片上传。
     */
    private String detectImageType(MultipartFile file) {
        byte[] header = new byte[12];
        int length;
        try (InputStream in = file.getInputStream()) {
            length = in.read(header);
        } catch (IOException e) {
            return null;
        }

        if (length >= 3
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF) {
            return "jpeg";
        }
        if (length >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 'P'
                && header[2] == 'N'
                && header[3] == 'G'
                && (header[4] & 0xFF) == 0x0D
                && (header[5] & 0xFF) == 0x0A
                && (header[6] & 0xFF) == 0x1A
                && (header[7] & 0xFF) == 0x0A) {
            return "png";
        }
        if (length >= 4
                && header[0] == 'G'
                && header[1] == 'I'
                && header[2] == 'F'
                && header[3] == '8') {
            return "gif";
        }
        if (length >= 12
                && header[0] == 'R'
                && header[1] == 'I'
                && header[2] == 'F'
                && header[3] == 'F'
                && header[8] == 'W'
                && header[9] == 'E'
                && header[10] == 'B'
                && header[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
