package com.storycraft.remote.aws.prompt.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.storycraft.remote.aws.prompt.service.CallPromptTemplateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * 呼叫提示模板服务实现
 * 通过腾讯云 CloudBase API 获取 Prompt 模板
 *
 * @author storycraft
 * @date 2025/10/05
 */
@Slf4j
//@Service
public class CallPromptTemplateServiceImpl implements CallPromptTemplateService {

    @Value("${prompt-manager.base-url}")
    private String baseUrl;

    @Value("${prompt-manager.prompt-id}")
    private String promptId;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * 获取提示模板
     *
     * @param token Prompt Manager Token
     * @return Prompt 内容
     */
    @Override

    public String getPromptTemplate(String token) {

        try {
            // 构建请求头
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json");
            headers.set("Authorization", "Bearer " + token);

            // 构建请求体
            JSONObject requestBody = new JSONObject();
            requestBody.put("action", "get");
            requestBody.put("id", promptId);


            // 发送请求
            HttpEntity<String> request = new HttpEntity<>(requestBody.toJSONString(), headers);
            log.info("发送请求 - URL: {}, Body: {}", baseUrl, requestBody);
            ResponseEntity<String> response = restTemplate.exchange(
                    baseUrl,
                    HttpMethod.POST,
                    request,
                    String.class
            );

            // 解析响应
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JSONObject responseBody = JSON.parseObject(response.getBody());

                if (responseBody.getBoolean("success")) {
                    JSONObject data = responseBody.getJSONObject("data");
                    String content = responseBody.getJSONObject("data").getJSONObject("0").getString("content");

                    log.info("成功获取 Prompt - ID: {}, Name: {}", promptId, data.getString("name"));
                    return content;
                } else {
                    String error = responseBody.getString("error");
                    String code = responseBody.getString("code");
                    log.error("获取 Prompt 失败 - ID: {}, Error: {}, Code: {}", promptId, error, code);
                    throw new RuntimeException("获取 Prompt 失败: " + error);
                }
            } else {
                log.error("请求失败 - HTTP Status: {}", response.getStatusCode());
                throw new RuntimeException("请求失败: HTTP " + response.getStatusCode());
            }

        } catch (Exception e) {
            log.error("获取 Prompt 异常 - ID: {}", promptId, e);
            throw new RuntimeException("获取 Prompt 异常: " + e.getMessage(), e);
        }
    }
}
