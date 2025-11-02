package com.storycraft.remote.volcengine;

import com.storycraft.remote.volcengine.service.VolcengineVideoService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 火山引擎视频生成服务测试
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@SpringBootTest
public class VolcengineVideoServiceTest {

    @Autowired
    private VolcengineVideoService volcengineVideoService;

    @Value("${volcengine.ark.api-key}")
    private String apiKey;

    private String taskId;

    @Test
    public void testCreateVideoTask() {
        log.info("========== 开始测试创建视频生成任务 ==========");

        // 准备测试数据
        String prompt = "一只可爱的小猫在阳光下玩耍";
        String resolution = "1080p";
        int duration = 5;

        log.info("测试参数 - prompt: {}, resolution: {}, duration: {}s", prompt, resolution, duration);

        // 创建视频生成任务
        log.info("开始创建视频生成任务...");
        String videoUrl = volcengineVideoService.generateVideoFromText(prompt, resolution, duration);

        assertNotNull(videoUrl, "视频URL不应为null");
        log.info("视频生成成功 - videoUrl: {}", videoUrl);

        log.info("========== 创建视频生成任务测试完成 ==========");
    }

    @Test
    public void testQueryTaskProgress() {
        log.info("========== 开始测试查询任务进度 ==========");

        // 替换为实际的任务ID进行测试
        String testTaskId = "your-task-id-here";

        log.info("查询任务ID: {}", testTaskId);

        // 构建请求
        String url = "https://ark.cn-beijing.volces.com/api/v3/contents/generations/tasks/" + testTaskId;

        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", "application/json");
        headers.set("Authorization", "Bearer " + apiKey);

        HttpEntity<String> entity = new HttpEntity<>(headers);

        log.info("发送GET请求 - URL: {}", url);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                String.class
            );

            log.info("响应状态码: {}", response.getStatusCode());
            log.info("响应内容: {}", response.getBody());

            assertNotNull(response.getBody(), "响应内容不应为null");
            assertTrue(response.getStatusCode().is2xxSuccessful(), "响应状态码应为2xx");

            log.info("========== 查询任务进度测试完成 ==========");

        } catch (Exception e) {
            log.error("查询任务进度失败", e);
            fail("查询任务进度失败: " + e.getMessage());
        }
    }
}
