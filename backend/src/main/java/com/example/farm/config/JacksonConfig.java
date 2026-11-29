package com.example.farm.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 统一 java.time 类型的 JSON 输入输出格式。
 *
 * <p>{@code spring.jackson.date-format} 只对 {@link java.util.Date} 生效，
 * 对 {@code LocalDateTime}/{@code LocalDate} 不生效，因此在这里按类型注册序列化和反序列化。</p>
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 注册 LocalDateTime / LocalDate 的序列化与反序列化格式。 */
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> {
            builder.serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(DATETIME));
            builder.deserializerByType(LocalDateTime.class, new LocalDateTimeDeserializer(DATETIME));
            builder.serializerByType(LocalDate.class, new LocalDateSerializer(DATE));
            // 空字符串也按 null 处理，避免 Element Plus 清空日期时传 "" 触发反序列化失败
            builder.deserializerByType(LocalDate.class, new JsonDeserializer<LocalDate>() {
                /**
                 * 空字符串或空白按 null 处理，兼容 Element Plus 清空日期时传空串。
                 */
                @Override
                public LocalDate deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
                    String text = p.getValueAsString();
                    if (text == null || text.trim().isEmpty()) {
                        return null;
                    }
                    return LocalDate.parse(text.trim(), DATE);
                }
            });
        };
    }
}
