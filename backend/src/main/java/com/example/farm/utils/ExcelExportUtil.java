package com.example.farm.utils;

import com.alibaba.excel.EasyExcel;
import com.example.farm.common.BusinessException;
import com.example.farm.common.ResultCode;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/**
 * 阶段9 Excel 导出工具：统一文件名、响应头和 EasyExcel 写出逻辑。
 */
public final class ExcelExportUtil {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    /** 工具类禁止实例化。 */
    private ExcelExportUtil() {
    }

    /**
     * 把数据写入 HttpServletResponse，浏览器/前端拿到的是 xlsx 附件。
     *
     * @param response       HTTP 响应
     * @param fileNamePrefix 文件名前缀，最终文件名形如「订单列表_20261114193000.xlsx」
     * @param sheetName      sheet 名称
     * @param headClass      带 @ExcelProperty 注解的表头 VO
     * @param data           导出行数据，可为空（空数据也会写出表头）
     */
    public static void write(HttpServletResponse response, String fileNamePrefix, String sheetName,
                             Class<?> headClass, List<?> data) {
        String fileName = fileNamePrefix + "_" + LocalDateTime.now().format(FILE_TIME) + ".xlsx";
        try {
            response.setContentType(XLSX_CONTENT_TYPE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            // RFC 5987 编码中文文件名；前端通过 axios 下载时可从该响应头取文件名
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment()
                            .filename(fileName, StandardCharsets.UTF_8)
                            .build()
                            .toString());
            // 跨域下载时，浏览器默认读不到 Content-Disposition，需要显式暴露
            response.setHeader(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS,
                    HttpHeaders.CONTENT_DISPOSITION);

            List<?> rows = data == null ? Collections.emptyList() : data;
            EasyExcel.write(response.getOutputStream(), headClass)
                    .sheet(sheetName)
                    .doWrite(rows);
        } catch (IOException e) {
            throw new BusinessException(ResultCode.ERROR.getCode(), "导出文件生成失败，请稍后重试");
        }
    }
}
