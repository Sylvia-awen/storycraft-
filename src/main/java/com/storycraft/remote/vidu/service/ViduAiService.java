package com.storycraft.remote.vidu.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Vidu AI 服务 - 用于生成背景音乐和音效
 *
 * @author szzj
 * @date 2025/10/09
 */
@Slf4j
@Service
public class ViduAiService {

    @Value("${vidu.api-key}")
    private String apiKey;

    @Value("${vidu.api-url:https://api.vidu.com/ent/v2/text2audio}")
    private String apiUrl;

    @Value("${vidu.default-model:audio1.0}")
    private String defaultModel;

    @Value("${vidu.default-duration:10}")
    private Integer defaultDuration;

    @Value("${vidu.polling-interval-seconds:3}")
    private Integer pollingIntervalSeconds;

    @Value("${vidu.max-polling-attempts:100}")
    private Integer maxPollingAttempts;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 生成背景音乐
     *
     * @param prompt 提示词描述
     * @param duration 音频时长（秒），范围 2-10
     * @return 音频文件的下载URL
     */
    public String generateBGM(String prompt, Integer duration) {
        log.info("开始生成背景音乐 - prompt: {}, duration: {}", prompt, duration);

        try {
            // 1. 创建音频生成任务
            String taskId = createAudioTask(prompt, duration);
            log.info("音频生成任务创建成功 - taskId: {}", taskId);

            // 2. 轮询查询任务状态
            String audioUrl = pollTaskStatus(taskId);
            log.info("背景音乐生成成功 - audioUrl: {}", audioUrl);

            return audioUrl;

        } catch (Exception e) {
            log.error("背景音乐生成失败 - prompt: {}", prompt, e);
            throw new RuntimeException("背景音乐生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 创建音频生成任务
     */
    private String createAudioTask(String prompt, Integer duration) throws IOException {
        // 构建请求参数
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", defaultModel);
        requestBody.put("prompt", prompt);
        requestBody.put("duration", duration != null ? duration : defaultDuration);
        requestBody.put("seed", 0); // 使用随机种子

        log.info("发送创建任务请求 - URL: {}, body: {}", apiUrl, requestBody);

        // 发送 POST 请求
        String responseJson = sendPostRequest(apiUrl, requestBody);

        log.info("创建任务响应: {}", responseJson);

        // 解析响应
        JsonNode responseNode = objectMapper.readTree(responseJson);
        String taskId = responseNode.get("task_id").asText();
        String state = responseNode.get("state").asText();

        if (!"created".equals(state) && !"queueing".equals(state)) {
            throw new RuntimeException("创建音频任务失败 - state: " + state);
        }

        return taskId;
    }

    /**
     * 轮询查询任务状态
     */
    private String pollTaskStatus(String taskId) throws IOException, InterruptedException {
        // 使用正确的查询端点
        String queryUrl = "https://api.vidu.com/ent/v2/tasks/" + taskId + "/creations";
        int attempts = 0;

        log.info("开始轮询任务状态 - queryUrl: {}", queryUrl);

        while (attempts < maxPollingAttempts) {
            attempts++;
            log.info("查询音频生成进度 - taskId: {}, queryUrl: {}, 第 {} 次", taskId, queryUrl, attempts);

            // 发送 GET 请求查询任务状态
            String responseJson = sendGetRequest(queryUrl);
            log.info("查询响应: {}", responseJson);
            JsonNode responseNode = objectMapper.readTree(responseJson);

            String state = responseNode.get("state").asText();
            log.info("任务状态: {}", state);

            switch (state) {
                case "success":
                    // 生成成功，从 creations 数组中获取音频URL
                    if (responseNode.has("creations") && responseNode.get("creations").isArray()
                            && responseNode.get("creations").size() > 0) {
                        JsonNode firstCreation = responseNode.get("creations").get(0);
                        if (firstCreation.has("url")) {
                            return firstCreation.get("url").asText();
                        }
                    }
                    throw new RuntimeException("响应中未找到音频 URL");

                case "failed":
                    // 生成失败
                    String errorMsg = responseNode.has("err_code")
                            ? responseNode.get("err_code").asText()
                            : "未知错误";
                    throw new RuntimeException("音频生成失败: " + errorMsg);

                case "created":
                case "queueing":
                case "processing":
                    // 继续轮询
                    TimeUnit.SECONDS.sleep(pollingIntervalSeconds);
                    break;

                default:
                    log.warn("未知的任务状态: {}", state);
                    TimeUnit.SECONDS.sleep(pollingIntervalSeconds);
            }
        }

        throw new RuntimeException("音频生成超时 - 超过最大轮询次数: " + maxPollingAttempts);
    }

    /**
     * 发送 POST 请求
     */
    private String sendPostRequest(String urlString, Map<String, Object> requestBody) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        try {
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Authorization", "Token " + apiKey);
            connection.setDoOutput(true);

            // 写入请求体
            String jsonBody = objectMapper.writeValueAsString(requestBody);
            connection.getOutputStream().write(jsonBody.getBytes(StandardCharsets.UTF_8));

            // 读取响应
            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                String errorResponse = readStream(connection.getErrorStream());
                throw new IOException("HTTP 请求失败 - code: " + responseCode + ", response: " + errorResponse);
            }

            return readStream(connection.getInputStream());

        } finally {
            connection.disconnect();
        }
    }

    /**
     * 发送 GET 请求
     */
    private String sendGetRequest(String urlString) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        try {
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Authorization", "Token " + apiKey);

            // 读取响应
            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                String errorResponse = readStream(connection.getErrorStream());
                throw new IOException("HTTP 请求失败 - code: " + responseCode + ", response: " + errorResponse);
            }

            return readStream(connection.getInputStream());

        } finally {
            connection.disconnect();
        }
    }

    /**
     * 读取输入流
     */
    private String readStream(InputStream inputStream) throws IOException {
        if (inputStream == null) {
            return "";
        }
        return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }
}
