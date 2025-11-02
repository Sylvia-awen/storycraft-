package com.storycraft.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * 防盗链Token生成器
 *
 * Token格式: Base64(过期时间戳 + ":" + 签名)
 * 签名规则: SHA256(过期时间 + 附件ID + 私钥)
 *
 * @author szzj
 * @date 2025/10/11
 */
@Slf4j
@Component
public class AntiHotlinkTokenGenerator {

    @Value("${anti-hotlink.secret-key}")
    private String secretKey;

    @Value("${anti-hotlink.expire-seconds}")
    private Long expireSeconds;

    /**
     * 生成防盗链token（过期时间封装在token内）
     *
     * @param fileId 文件ID
     * @return token字符串，格式: Base64(expireTime:signature)
     */
    public String generateToken(String fileId) {
        long expireTime = System.currentTimeMillis() / 1000 + expireSeconds;
        return generateToken(fileId, expireTime);
    }

    /**
     * 生成防盗链token（指定过期时间）
     *
     * @param fileId 文件ID
     * @param expireTime 过期时间戳（秒）
     * @return token字符串，格式: Base64(expireTime:signature)
     */
    public String generateToken(String fileId, long expireTime) {
        try {
            // 生成签名
            String signature = generateSignature(fileId, expireTime);

            // 组合: 过期时间:签名
            String tokenContent = expireTime + ":" + signature;

            // Base64编码
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(tokenContent.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-256算法不存在", e);
            throw new RuntimeException("生成token失败", e);
        }
    }

    /**
     * 验证token是否有效（从token中解析过期时间）
     *
     * @param token 待验证的token
     * @param fileId 文件ID
     * @return 验证结果
     */
    public TokenValidationResult validateToken(String token, String fileId) {
        // 1. 检查token是否为空
        if (token == null || token.trim().isEmpty()) {
            return TokenValidationResult.MISSING;
        }

        try {
            // 2. Base64解码
            byte[] decoded = Base64.getUrlDecoder().decode(token);
            String tokenContent = new String(decoded, StandardCharsets.UTF_8);

            // 3. 解析 expireTime:signature
            String[] parts = tokenContent.split(":", 2);
            if (parts.length != 2) {
                return TokenValidationResult.INVALID;
            }

            long expireTime = Long.parseLong(parts[0]);
            String providedSignature = parts[1];

            // 4. 检查是否过期
            long currentTime = System.currentTimeMillis() / 1000;
            if (currentTime > expireTime) {
                return TokenValidationResult.EXPIRED;
            }

            // 5. 验证签名
            String expectedSignature = generateSignature(fileId, expireTime);
            if (!expectedSignature.equals(providedSignature)) {
                return TokenValidationResult.INVALID;
            }

            return TokenValidationResult.VALID;

        } catch (IllegalArgumentException e) {
            log.warn("Token格式错误 - token: {}", token);
            return TokenValidationResult.INVALID;
        } catch (Exception e) {
            log.error("Token验证失败", e);
            return TokenValidationResult.INVALID;
        }
    }

    /**
     * 生成签名
     *
     * @param fileId 文件ID
     * @param expireTime 过期时间戳（秒）
     * @return 签名字符串
     */
    private String generateSignature(String fileId, long expireTime) throws NoSuchAlgorithmException {
        String source = expireTime + fileId + secretKey;
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(source.getBytes(StandardCharsets.UTF_8));
        return bytesToHex(hash);
    }

    /**
     * 字节数组转十六进制字符串
     *
     * @param bytes 字节数组
     * @return 十六进制字符串
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    /**
     * 获取配置的过期时间（秒）
     *
     * @return 过期时间秒数
     */
    public Long getExpireSeconds() {
        return expireSeconds;
    }

    /**
     * Token验证结果枚举
     */
    public enum TokenValidationResult {
        VALID("有效"),
        MISSING("链接不合法"),
        INVALID("token不合法"),
        EXPIRED("token已过期");

        private final String message;

        TokenValidationResult(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }
    }
}
