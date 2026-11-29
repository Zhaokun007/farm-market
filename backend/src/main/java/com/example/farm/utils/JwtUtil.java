package com.example.farm.utils;

import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import cn.hutool.jwt.JWTValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * JWT 工具：生成、解析、验签。
 *
 * <p>密钥和有效期来自配置，不再硬编码：
 * <ul>
 *   <li>{@code farm.jwt.secret}，默认取环境变量 {@code JWT_SECRET}；</li>
 *   <li>{@code farm.jwt.expire-days}，默认 7 天。</li>
 * </ul>
 * 生产环境必须通过环境变量 {@code JWT_SECRET} 覆盖默认值。</p>
 */
@Component
public class JwtUtil {

    private final byte[] secretBytes;
    private final long expireMillis;

    public JwtUtil(@Value("${farm.jwt.secret}") String secret,
                   @Value("${farm.jwt.expire-days:7}") long expireDays) {
        if (secret == null || secret.trim().isEmpty()) {
            throw new IllegalStateException("JWT 密钥不能为空，请配置 farm.jwt.secret 或环境变量 JWT_SECRET");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expireMillis = expireDays * 24 * 60 * 60 * 1000L;
    }

    /** 为指定用户签发 JWT，payload 含 userId、role 与过期时间。 */
    public String createToken(Integer userId, String role) {
        return JWT.create()
                .setPayload("userId", userId)
                .setPayload("role", role)
                .setExpiresAt(new java.util.Date(System.currentTimeMillis() + expireMillis))
                .setKey(secretBytes)
                .sign();
    }

    /** 解析 token 并绑定验签密钥。 */
    public JWT parse(String token) {
        return JWTUtil.parseToken(token).setKey(secretBytes);
    }

    /** 校验签名与过期时间，任一失败返回 false。 */
    public boolean verify(String token) {
        try {
            if (!JWTUtil.verify(token, secretBytes)) {
                return false;
            }
            // JWTUtil.verify 只校验签名，这里再校验 exp/nbf 时间
            JWTValidator.of(JWTUtil.parseToken(token).setKey(secretBytes)).validateDate();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
