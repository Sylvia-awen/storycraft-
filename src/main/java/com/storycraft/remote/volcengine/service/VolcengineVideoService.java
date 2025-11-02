package com.storycraft.remote.volcengine.service;

import com.storycraft.config.ModelMappingConfig;
import com.volcengine.ark.runtime.model.content.generation.CreateContentGenerationTaskRequest;
import com.volcengine.ark.runtime.model.content.generation.CreateContentGenerationTaskResult;
import com.volcengine.ark.runtime.model.content.generation.GetContentGenerationTaskRequest;
import com.volcengine.ark.runtime.model.content.generation.GetContentGenerationTaskResponse;
import com.volcengine.ark.runtime.service.ArkService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 火山引擎视频生成服务(使用官方SDK)
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@Service
public class VolcengineVideoService {

    @Value("${volcengine.ark.api-key}")
    private String apiKey;

    @Value("${volcengine.ark.video-model}")
    private String videoModel;

    @Value("${volcengine.ark.default-resolution:1080p}")
    private String defaultResolution;

    @Value("${volcengine.ark.default-duration:5}")
    private int defaultDuration;

    @Value("${volcengine.ark.polling-interval-seconds:3}")
    private int pollingIntervalSeconds;

    private ArkService arkService;

    @Autowired
    private ModelMappingConfig modelMappingConfig;

    public VolcengineVideoService(@Value("${volcengine.ark.api-key}") String apiKey) {
        this.arkService = ArkService.builder()
                .apiKey(apiKey)
                .build();
        log.info("Volcengine ArkService 初始化成功");
    }

    @PreDestroy
    public void destroy() {
        if (arkService != null) {
            arkService.shutdownExecutor();
            log.info("Volcengine ArkService 已关闭");
        }
    }

    /**
     * 文本生成视频
     */
    public String generateVideoFromText(String prompt) {
        return generateVideoFromText(prompt, defaultResolution, defaultDuration);
    }

    /**
     * 文本生成视频(带参数)
     */
    public String generateVideoFromText(String prompt, String resolution, int duration) {
        return generateVideoFromText(prompt, null, resolution, null, duration, null, null, null, null, null, null);
    }

    /**
     * 文本生成视频(完整参数)
     *
     * @param prompt 提示词
     * @param modelName 模型名称
     * @param resolution 分辨率 (480p/720p/1080p)
     * @param ratio 宽高比 (16:9/4:3/1:1/3:4/9:16/21:9)
     * @param duration 时长(秒) (3-12)
     * @param fps 帧率 (16/24)
     * @param watermark 是否添加水印
     * @param seed 种子值
     * @param cameraFixed 是否固定摄像头
     * @param returnLastFrame 是否返回尾帧
     * @param callbackUrl 回调URL
     * @return 视频URL
     */
    public String generateVideoFromText(String prompt, String modelName, String resolution, String ratio,
                                        Integer duration, Integer fps, Boolean watermark, Integer seed,
                                        Boolean cameraFixed, Boolean returnLastFrame, String callbackUrl) {
        long startTime = System.currentTimeMillis();

        // 获取模型ID
        String modelId = (modelName != null && !modelName.isEmpty())
                ? modelMappingConfig.getVideoModelId(modelName)
                : videoModel;

        log.info("开始文本生成视频 - prompt: {}, modelName: {}, modelId: {}, resolution: {}, duration: {}",
                prompt, modelName, modelId, resolution, duration);

        try {
            // 构建内容列表
            List<CreateContentGenerationTaskRequest.Content> contents = new ArrayList<>();

            // 构建完整提示词(包含文本命令参数)
            String fullPrompt = buildPromptWithCommands(modelId, prompt, resolution, ratio, duration, fps,
                    watermark, seed, cameraFixed);
            contents.add(CreateContentGenerationTaskRequest.Content.builder()
                    .type("text")
                    .text(fullPrompt)
                    .build());

            // 创建任务请求
            CreateContentGenerationTaskRequest.Builder requestBuilder = CreateContentGenerationTaskRequest.builder()
                    .model(modelId)
                    .content(contents);

            // 添加可选参数
            if (returnLastFrame != null && returnLastFrame) {
                requestBuilder.returnLastFrame(true);
            }
            if (callbackUrl != null && !callbackUrl.isEmpty()) {
                requestBuilder.callbackUrl(callbackUrl);
            }

            CreateContentGenerationTaskRequest createRequest = requestBuilder.build();

            // 创建任务
            CreateContentGenerationTaskResult createResult = arkService.createContentGenerationTask(createRequest);
            String taskId = createResult.getId();
            log.info("视频生成任务已创建 - taskId: {}", taskId);

            // 轮询查询任务状态
            String videoUrl = pollTaskStatus(taskId);

            long endTime = System.currentTimeMillis();
            long duration_ms = endTime - startTime;
            log.info("文本生成视频完成 - taskId: {}, 总耗时: {} ms ({} s)",
                    taskId, duration_ms, String.format("%.2f", duration_ms / 1000.0));
            return videoUrl;

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long duration_ms = endTime - startTime;
            log.error("文本生成视频失败 - 耗时: {} ms", duration_ms, e);
            throw new RuntimeException("文本生成视频失败: " + e.getMessage(), e);
        }
    }

    /**
     * 图生视频
     */
    public String generateVideoFromImage(String prompt, String imageUrl) {
        return generateVideoFromImage(prompt, imageUrl, defaultResolution, defaultDuration);
    }

    /**
     * 图生视频(带参数)
     */
    public String generateVideoFromImage(String prompt, String imageUrl, String resolution, int duration) {
        return generateVideoFromImage(prompt, imageUrl, null, resolution, null, duration, null, null, null, null, null, null);
    }

    /**
     * 图生视频(完整参数)
     *
     * @param prompt 提示词
     * @param imageUrl 图片URL
     * @param modelName 模型名称
     * @param resolution 分辨率 (480p/720p/1080p)
     * @param ratio 宽高比 (16:9/4:3/1:1/3:4/9:16/21:9/keep_ratio/adaptive)
     * @param duration 时长(秒) (3-12)
     * @param fps 帧率 (16/24)
     * @param watermark 是否添加水印
     * @param seed 种子值
     * @param cameraFixed 是否固定摄像头
     * @param returnLastFrame 是否返回尾帧
     * @param callbackUrl 回调URL
     * @return 视频URL
     */
    public String generateVideoFromImage(String prompt, String imageUrl, String modelName, String resolution,
                                         String ratio, Integer duration, Integer fps, Boolean watermark,
                                         Integer seed, Boolean cameraFixed, Boolean returnLastFrame, String callbackUrl) {
        long startTime = System.currentTimeMillis();

        // 获取模型ID
        String modelId = (modelName != null && !modelName.isEmpty())
                ? modelMappingConfig.getVideoModelId(modelName)
                : videoModel;

        log.info("开始图生视频 - prompt: {},  modelName: {}, modelId: {}, resolution: {}, duration: {}",
                prompt, modelName, modelId, resolution, duration);

        try {
            // 构建内容列表
            List<CreateContentGenerationTaskRequest.Content> contents = new ArrayList<>();

            // 构建完整提示词(包含文本命令参数)
            String fullPrompt = buildPromptWithCommands(modelId, prompt, resolution, ratio, duration, fps,
                    watermark, seed, cameraFixed);
            contents.add(CreateContentGenerationTaskRequest.Content.builder()
                    .type("text")
                    .text(fullPrompt)
                    .build());

            // 首帧图片
            contents.add(CreateContentGenerationTaskRequest.Content.builder()
                    .type("image_url")
                    .imageUrl(CreateContentGenerationTaskRequest.ImageUrl.builder()
                            .url(imageUrl)
                            .build())
                    .build());

            // 创建任务请求
            CreateContentGenerationTaskRequest.Builder requestBuilder = CreateContentGenerationTaskRequest.builder()
                    .model(modelId)
                    .content(contents);

            // 添加可选参数
            if (returnLastFrame != null && returnLastFrame) {
                requestBuilder.returnLastFrame(true);
            }
            if (callbackUrl != null && !callbackUrl.isEmpty()) {
                requestBuilder.callbackUrl(callbackUrl);
            }

            CreateContentGenerationTaskRequest createRequest = requestBuilder.build();

            // 创建任务
            CreateContentGenerationTaskResult createResult = arkService.createContentGenerationTask(createRequest);
            String taskId = createResult.getId();
            log.info("视频生成任务已创建 - taskId: {}", taskId);

            // 轮询查询任务状态
            String videoUrl = pollTaskStatus(taskId);

            long endTime = System.currentTimeMillis();
            long duration_ms = duration;
            log.info("图生视频完成 - taskId: {}, 总耗时: {} ms ({} s)",
                    taskId, duration_ms, String.format("%.2f", duration_ms / 1000.0));
            return videoUrl;

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long duration_ms = endTime - startTime;
            log.error("图生视频失败 - 耗时: {} ms", duration_ms, e);
            throw new RuntimeException("图生视频失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建包含文本命令参数的完整提示词
     *
     * @param modelId 模型ID
     * @param prompt 基础提示词
     * @param resolution 分辨率
     * @param ratio 宽高比
     * @param duration 时长
     * @param fps 帧率
     * @param watermark 水印
     * @param seed 种子值
     * @param cameraFixed 固定摄像头
     * @return 完整提示词
     */
    private String buildPromptWithCommands(String modelId, String prompt, String resolution, String ratio, Integer duration,
                                           Integer fps, Boolean watermark, Integer seed, Boolean cameraFixed) {
        StringBuilder fullPrompt = new StringBuilder(prompt);

        // 添加分辨率参数
        if (resolution != null && !resolution.isEmpty()) {
            fullPrompt.append(" --resolution ").append(resolution);
        } else {
            fullPrompt.append(" --resolution ").append(defaultResolution);
        }

        // 添加宽高比参数
        if (ratio != null && !ratio.isEmpty()) {
            fullPrompt.append(" --ratio ").append(ratio);
        } else {
            // 默认使用9:16比例
            fullPrompt.append(" --ratio 9:16");
        }

        // 添加时长参数（仅当模型支持时）
//        boolean supportsDuration = modelMappingConfig.supportsVideoDuration(modelId);
//        if (supportsDuration) {
//            if (duration != null && duration > 0) {
//                fullPrompt.append(" --duration ").append(duration);
//            } else {
//                fullPrompt.append(" --duration ").append(defaultDuration);
//            }
//            log.info("模型支持duration参数 - modelId: {}, duration: {}", modelId, duration != null ? duration : defaultDuration);
//        } else {
//            log.info("模型不支持duration参数，跳过 - modelId: {}", modelId);
//        }
        fullPrompt.append(" --duration ").append(duration);

        // 添加帧率参数
        if (fps != null && fps > 0) {
            fullPrompt.append(" --fps ").append(fps);
        }

        // 添加水印参数
        if (watermark != null) {
            fullPrompt.append(" --watermark ").append(watermark);
        } else {
            fullPrompt.append(" --watermark false");
        }

        // 添加种子值参数
        if (seed != null) {
            fullPrompt.append(" --seed ").append(seed);
        }

        // 添加固定摄像头参数
        if (cameraFixed != null) {
            fullPrompt.append(" --camerafixed ").append(cameraFixed);
        } else {
            fullPrompt.append(" --camerafixed false");
        }

        String result = fullPrompt.toString();
        log.info("构建完整提示词: {}", result);
        return result;
    }

    /**
     * 轮询查询任务状态
     */
    private String pollTaskStatus(String taskId) {
        log.info("开始轮询任务状态 - taskId: {}", taskId);

        int attemptCount = 0;
        int maxAttempts = 200; // 最多轮询 200 次(约 10 分钟)

        GetContentGenerationTaskRequest getRequest = GetContentGenerationTaskRequest.builder()
                .taskId(taskId)
                .build();

        while (attemptCount < maxAttempts) {
            try {
                attemptCount++;
                GetContentGenerationTaskResponse getResponse = arkService.getContentGenerationTask(getRequest);
                String status = getResponse.getStatus();

                log.info("任务状态查询 - taskId: {}, status: {}, attempt: {}/{}",
                        taskId, status, attemptCount, maxAttempts);

                if ("succeeded".equalsIgnoreCase(status)) {
                    log.info("视频生成成功 - taskId: {}", taskId);
                    String videoUrl = extractVideoUrl(getResponse);
                    log.info("视频URL: {}", videoUrl);
                    return videoUrl;
                } else if ("failed".equalsIgnoreCase(status)) {
                    log.error("视频生成失败 - taskId: {}, response: {}", taskId, getResponse);
                    throw new RuntimeException("视频生成失败: " + status);
                } else {
                    // 任务进行中,等待后重试
                    TimeUnit.SECONDS.sleep(pollingIntervalSeconds);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("轮询被中断 - taskId: {}", taskId);
                throw new RuntimeException("视频生成任务被中断", e);
            } catch (Exception e) {
                log.error("查询任务状态失败 - taskId: {}", taskId, e);
                throw new RuntimeException("查询任务状态失败", e);
            }
        }

        throw new RuntimeException("视频生成超时 - taskId: " + taskId);
    }

    /**
     * 从响应中提取视频URL
     */
    private String extractVideoUrl(GetContentGenerationTaskResponse response) {
        try {
            // 从响应的content字段中获取videoUrl
            if (response.getContent() != null) {
                String videoUrl = response.getContent().getVideoUrl();
                if (videoUrl != null && !videoUrl.isEmpty()) {
                    log.info("成功提取视频URL: {}", videoUrl);
                    return videoUrl;
                }
            }
            throw new RuntimeException("响应中不包含视频URL: " + response);
        } catch (Exception e) {
            log.error("提取视频URL失败", e);
            throw new RuntimeException("无法从响应中提取视频URL: " + e.getMessage(), e);
        }
    }
}
