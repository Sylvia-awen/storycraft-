package com.storycraft.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Gemini Service 手动测试
 * 用于验证 Gemini API 配置是否正确
 *
 * @author szzj
 * @date 2025/10/16
 */
@SpringBootTest
public class GeminiServiceManualTest {

    @Autowired
    private GeminiService geminiService;

    @Value("${gemini.api-key}")
    private String apiKey;

    @Value("${gemini.base-url}")
    private String baseUrl;

    @Value("${gemini.model}")
    private String model;

    @Test
    public void testGeminiConnection() {
        System.out.println("========================================");
        System.out.println("Gemini API 配置信息:");
        System.out.println("========================================");
        System.out.println("Base URL: " + baseUrl);
        System.out.println("Model: " + model);
        System.out.println("API Key: " + maskApiKey(apiKey));
        System.out.println("API Key (完整): " + apiKey);
        System.out.println("API Key 长度: " + (apiKey != null ? apiKey.length() : "null"));
        System.out.println("API Key 前缀: " + (apiKey != null && apiKey.length() >= 5 ? apiKey.substring(0, 5) : "N/A"));
        System.out.println("请求地址: " + baseUrl + "/chat/completions");
        System.out.println("========================================");
        System.out.println();

        try {
            System.out.println("正在发送测试请求...");
            System.out.println("测试消息: Hello, can you reply with just 'OK'?");
            System.out.println();

            String response = geminiService.chat("Hello, can you reply with just 'OK'?");

            System.out.println("========================================");
            System.out.println("✓ Gemini API 测试成功!");
            System.out.println("========================================");
            System.out.println("响应内容: " + response);
            System.out.println("========================================");
        } catch (Exception e) {
            System.err.println("========================================");
            System.err.println("✗ Gemini API 测试失败!");
            System.err.println("========================================");
            System.err.println("错误类型: " + e.getClass().getName());
            System.err.println("错误消息: " + e.getMessage());
            System.err.println("========================================");
            System.err.println("完整堆栈跟踪:");
            System.err.println("========================================");
            e.printStackTrace();
            System.err.println("========================================");

            // 提取更详细的错误信息
            if (e.getCause() != null) {
                System.err.println("根本原因: " + e.getCause().getMessage());
                System.err.println("========================================");
            }
        }
    }

    /**
     * 遮蔽 API Key 的中间部分用于日志显示
     */
    private String maskApiKey(String key) {
        if (key == null || key.length() < 10) {
            return "****";
        }
        int prefixLen = Math.min(10, key.length() / 4);
        int suffixLen = Math.min(6, key.length() / 4);
        String prefix = key.substring(0, prefixLen);
        String suffix = key.substring(key.length() - suffixLen);
        return prefix + "..." + suffix;
    }
}
