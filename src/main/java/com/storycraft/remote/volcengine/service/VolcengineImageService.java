package com.storycraft.remote.volcengine.service;

import com.storycraft.common.AiGenerationException;
import com.storycraft.common.ImageValidator;
import com.storycraft.config.ModelMappingConfig;
import com.storycraft.remote.file.service.FileService;
import com.volcengine.ark.runtime.service.ArkService;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import javax.annotation.PreDestroy;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 火山引擎图片生成服务(使用官方SDK)
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@Service
public class VolcengineImageService {

    @Value("${volcengine.ark.api-key}")
    private String apiKey;

    @Value("${volcengine.ark.image-model:doubao-seedream-3-0-t2i-250415}")
    private String imageModel;

    @Value("${volcengine.ark.default-image-size:512x512}")
    private String defaultImageSize;

    @Value("${volcengine.ark.default-guidance-scale:2.5}")
    private Double defaultGuidanceScale;

    private static final String IMAGE_GENERATE_URL = "https://ark.cn-beijing.volces.com/api/v3/images/generations";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    @Autowired
    private FileService fileService;

    @Autowired
    private ModelMappingConfig modelMappingConfig;

    @Autowired
    private com.storycraft.mapper.AttachmentMapper attachmentMapper;

    @PreDestroy
    public void destroy() {
        httpClient.dispatcher().executorService().shutdown();
        httpClient.connectionPool().evictAll();
        log.info("Volcengine Image HTTP客户端已关闭");
    }

    /**
     * 文本生成图片
     *
     * @param prompt 提示词
     * @return 图片URL列表
     */
    public List<String> generateImage(String prompt) {
        return generateImage(prompt, null, defaultImageSize, defaultGuidanceScale, false, 3, null, null);
    }

    /**
     * 文本生成图片(带参数)
     *
     * @param prompt 提示词
     * @param model 模型名称,如果为null则使用默认模型
     * @param size 图片尺寸 (如: 512x512, 1024x1024)
     * @param guidanceScale 引导强度
     * @param watermark 是否添加水印
     * @param count 生成数量,默认3张
     * @param userId 用户ID,用于存储文件
     * @param durationMillis 持续时长(毫秒),用于设置图片展示时长
     * @return 文件ID列表
     */
    public List<String> generateImage(String prompt, String model, String size, Double guidanceScale,
                                      boolean watermark, Integer count, String userId, Integer durationMillis) {
        long startTime = System.currentTimeMillis();
        String modelName = (model != null && !model.isEmpty()) ? model : null;
        String modelId = modelName != null ? modelMappingConfig.getModelId(modelName) : imageModel;
        int generateCount = (count != null && count > 0) ? count : 3;

        // 检查是否为 doubao-seedream-4.0 模型,支持组图功能
        boolean supportSequentialGeneration = "doubao-seedream-4-0-250828".equals(modelId);

        log.info("开始批量生成图片 - prompt: {}, modelName: {}, modelId: {}, count: {}, supportSequential: {}",
                prompt, modelName, modelId, generateCount, supportSequentialGeneration);

        List<String> allFileIds = new ArrayList<>();

        try {
            if (supportSequentialGeneration && generateCount > 1) {
                // 使用组图功能一次性生成多张
                log.info("使用组图功能生成 {} 张图片", generateCount);
                allFileIds = generateImagesWithSequential(prompt, modelId, size, guidanceScale,
                        watermark, generateCount, userId, durationMillis);
            } else {
                // 循环调用API生成多张图片
                for (int i = 0; i < generateCount; i++) {
                    log.info("正在生成第 {}/{} 张图片", i + 1, generateCount);
                    String fileId = generateSingleImage(prompt, modelId, size, guidanceScale, watermark, userId, durationMillis);
                    allFileIds.add(fileId);
                    log.info("第 {}/{} 张图片生成成功 - fileId: {}", i + 1, generateCount, fileId);
                }
            }

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            log.info("批量图片生成成功 - 数量: {}, 总耗时: {} ms ({} s), fileIds: {}",
                    allFileIds.size(), duration, String.format("%.2f", duration / 1000.0), allFileIds);
            return allFileIds;

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            log.error("批量生成图片失败 - prompt: {}, 已生成: {}/{}, 耗时: {} ms",
                    prompt, allFileIds.size(), generateCount, duration, e);
            throw new RuntimeException("批量生成图片失败: " + e.getMessage(), e);
        }
    }

    /**
     * 循环生成多张图片
     *
     * @param prompt 提示词
     * @param modelId 模型ID
     * @param size 图片尺寸
     * @param guidanceScale 引导强度
     * @param watermark 是否添加水印
     * @param count 生成数量
     * @param userId 用户ID
     * @param durationMillis 持续时长(毫秒)
     * @return 文件ID列表
     */
    private List<String> generateImagesWithSequential(String prompt, String modelId, String size,
                                                      Double guidanceScale, boolean watermark,
                                                      Integer count, String userId, Integer durationMillis) {
        List<String> fileIds = new ArrayList<>();

        // 循环调用API生成多张图片
        for (int i = 0; i < count; i++) {
            try {
                log.info("正在生成第 {}/{} 张图片(循环模式)", i + 1, count);
                String fileId = generateSingleImage(prompt, modelId, size, guidanceScale, watermark, userId, durationMillis);
                fileIds.add(fileId);
                log.info("第 {}/{} 张图片生成成功(循环模式) - fileId: {}", i + 1, count, fileId);
            } catch (Exception e) {
                log.error("第 {}/{} 张图片生成失败(循环模式)", i + 1, count, e);
                // 继续生成下一张，不中断整个流程
            }
        }

        if (fileIds.isEmpty()) {
            throw new RuntimeException("所有图片生成均失败");
        }

        log.info("循环生成完成 - 成功: {}/{}", fileIds.size(), count);
        return fileIds;
    }

    /**
     * 图生图
     *
     * @param prompt 提示词
     * @param model 模型名称
     * @param sourceFileIds 源图片文件ID列表(最多10张)
     * @param size 图片尺寸
     * @param guidanceScale 引导强度
     * @param watermark 是否添加水印
     * @param count 生成数量
     * @param userId 用户ID
     * @return 文件ID列表
     */
    public List<String> image2Image(String prompt, String model, List<String> sourceFileIds, String size,
                                    Double guidanceScale, boolean watermark, Integer count, String userId) {
        long startTime = System.currentTimeMillis();
        String modelName = (model != null && !model.isEmpty()) ? model : null;
        String modelId = modelName != null ? modelMappingConfig.getModelId(modelName) : imageModel;
        int generateCount = (count != null && count > 0) ? count : 3;

        // 校验源图片数量
        if (sourceFileIds == null || sourceFileIds.isEmpty()) {
            throw new IllegalArgumentException("源图片文件ID列表不能为空");
        }
        if (sourceFileIds.size() > 10) {
            throw new IllegalArgumentException("源图片数量不能超过10张,当前: " + sourceFileIds.size());
        }

        log.info("开始图生图 - prompt: {}, modelName: {}, modelId: {}, sourceFileIds: {}, count: {}",
                prompt, modelName, modelId, sourceFileIds, generateCount);

        List<String> allFileIds = new ArrayList<>();

        try {
            // 下载并校验所有源图片,转换为base64列表
            List<String> sourceImageBase64List = new ArrayList<>();
            for (String sourceAttachmentId : sourceFileIds) {
                // 1. 根据attachmentId查询获取S3 objectKey
                com.storycraft.domain.AttachmentDO attachment = attachmentMapper.selectById(Long.parseLong(sourceAttachmentId));
                if (attachment == null) {
                    throw new IllegalArgumentException("附件不存在，attachmentId: " + sourceAttachmentId);
                }
                String s3ObjectKey = attachment.getFileUrl();
                if (s3ObjectKey == null || s3ObjectKey.isEmpty()) {
                    throw new IllegalArgumentException("附件的file_url为空，attachmentId: " + sourceAttachmentId);
                }
                log.info("查询到S3对象键 - attachmentId: {}, objectKey: {}", sourceAttachmentId, s3ObjectKey);

                // 2. 下载图片
                byte[] sourceImageBytes = fileService.downloadFile(s3ObjectKey);
                log.info("源图片已加载 - attachmentId: {}, objectKey: {}, size: {} bytes", sourceAttachmentId, s3ObjectKey, sourceImageBytes.length);

                // 校验图片格式和尺寸
                ImageValidator.validateImageForGeneration(sourceImageBytes, s3ObjectKey);

                // 获取图片格式
                String imageFormat = ImageValidator.getImageFormat(sourceImageBytes);
                if ("unknown".equals(imageFormat)) {
                    throw new IllegalArgumentException("无法识别图片格式 - objectKey: " + s3ObjectKey);
                }

                // 转换为base64并添加data URL前缀
                String base64Data = Base64.getEncoder().encodeToString(sourceImageBytes);
                String sourceImageBase64 = String.format("data:image/%s;base64,%s", imageFormat, base64Data);
                sourceImageBase64List.add(sourceImageBase64);
                log.info("源图片已转换为base64 - attachmentId: {}, objectKey: {}, format: {}", sourceAttachmentId, s3ObjectKey, imageFormat);
            }

            log.info("所有源图片已加载完成 - 数量: {}", sourceImageBase64List.size());

            // 图生图不支持组图功能,使用循环调用API生成多张图片
            for (int i = 0; i < generateCount; i++) {
                log.info("正在生成第 {}/{} 张图片(图生图)", i + 1, generateCount);
                String fileId = generateSingleImageFromImage(prompt, modelId, sourceImageBase64List, size,
                        guidanceScale, watermark, userId);
                allFileIds.add(fileId);
                log.info("第 {}/{} 张图片生成成功(图生图) - fileId: {}", i + 1, generateCount, fileId);
            }

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            log.info("图生图批量生成成功 - 数量: {}, 总耗时: {} ms ({} s), fileIds: {}",
                    allFileIds.size(), duration, String.format("%.2f", duration / 1000.0), allFileIds);
            return allFileIds;

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            log.error("图生图批量生成失败 - prompt: {}, sourceFileIds: {}, 已生成: {}/{}, 耗时: {} ms",
                    prompt, sourceFileIds, allFileIds.size(), generateCount, duration, e);
            throw new RuntimeException("图生图批量生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 生成单张图片(图生图)
     *
     * @param prompt 提示词
     * @param modelId 模型ID
     * @param sourceImageBase64List 源图片base64列表
     * @param size 图片尺寸
     * @param guidanceScale 引导强度
     * @param watermark 是否添加水印
     * @param userId 用户ID
     * @return 文件ID
     */
    private String generateSingleImageFromImage(String prompt, String modelId, List<String> sourceImageBase64List,
                                                String size, Double guidanceScale, boolean watermark, String userId) {
        try {
            // 构建请求体,添加源图片
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", modelId);
            requestBody.put("prompt", prompt);

            // 如果只有一张源图片,使用字符串;多张使用数组
            if (sourceImageBase64List.size() == 1) {
                requestBody.put("image", sourceImageBase64List.get(0));
            } else {
                requestBody.put("image", sourceImageBase64List);  // 多张图片传递数组
            }
            requestBody.put("size", size);
//            requestBody.put("guidance_scale", guidanceScale);
            requestBody.put("watermark", watermark);
            requestBody.put("response_format", "b64_json");

            return executeImageGeneration(requestBody, userId, "图生图", null);  // 图生图暂不支持duration

        } catch (Exception e) {
            log.error("单张图片生成失败(图生图) - prompt: {}", prompt, e);
            throw new RuntimeException("单张图片生成失败(图生图): " + e.getMessage(), e);
        }
    }

    /**
     * 生成单张图片(文生图)
     *
     * @param prompt 提示词
     * @param modelId 模型ID
     * @param size 图片尺寸
     * @param guidanceScale 引导强度
     * @param watermark 是否添加水印
     * @param userId 用户ID
     * @param durationMillis 持续时长(毫秒)
     * @return 文件ID
     */
    private String generateSingleImage(String prompt, String modelId, String size,
                                       Double guidanceScale, boolean watermark, String userId, Integer durationMillis) {
        try {
            // 构建请求体
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", modelId);
            requestBody.put("prompt", prompt);
            requestBody.put("size", size);
//            requestBody.put("guidance_scale", guidanceScale);
            requestBody.put("watermark", watermark);
            requestBody.put("response_format", "b64_json");

            return executeImageGeneration(requestBody, userId, "文生图", durationMillis);

        } catch (Exception e) {
            log.error("单张图片生成失败(文生图) - prompt: {}", prompt, e);
            throw new RuntimeException("单张图片生成失败(文生图): " + e.getMessage(), e);
        }
    }

    /**
     * 执行图片生成请求(通用方法)
     *
     * @param requestBody 请求体
     * @param userId 用户ID
     * @param type 类型(文生图/图生图)
     * @param durationMillis 持续时长(毫秒)
     * @return 文件ID
     */
    private String executeImageGeneration(JSONObject requestBody, String userId, String type, Integer durationMillis) {
        try {

            Request request = new Request.Builder()
                    .url(IMAGE_GENERATE_URL)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(requestBody.toJSONString(), JSON_MEDIA_TYPE))
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    log.error("{}失败 - code: {}, body: {}", type, response.code(), responseBody);

                    // 尝试解析错误响应
                    try {
                        JSONObject errorResponse = JSON.parseObject(responseBody);
                        JSONObject error = errorResponse.getJSONObject("error");
                        if (error != null) {
                            String errorCode = error.getString("code");
                            String errorMessage = error.getString("message");
                            log.error("{}失败 - errorCode: {}, errorMessage: {}", type, errorCode, errorMessage);
                            throw AiGenerationException.forImage(errorCode, errorMessage);
                        }
                    } catch (AiGenerationException e) {
                        // 重新抛出AiGenerationException
                        throw e;
                    } catch (Exception e) {
                        // JSON解析失败,使用原始错误信息
                        log.warn("无法解析错误响应JSON: {}", responseBody);
                    }

                    // 如果无法解析错误响应,抛出通用异常
                    throw new IOException("图片生成失败: HTTP " + response.code() + ", " + responseBody);
                }

                JSONObject result = JSON.parseObject(responseBody);

                // 检查响应中是否包含错误信息（即使HTTP状态码是200）
                if (result.containsKey("error")) {
                    JSONObject error = result.getJSONObject("error");
                    String errorCode = error.getString("code");
                    String errorMessage = error.getString("message");
                    log.error("{}失败(响应包含错误) - errorCode: {}, errorMessage: {}", type, errorCode, errorMessage);
                    throw AiGenerationException.forImage(errorCode, errorMessage);
                }

                // 提取图片base64并存储为文件
                JSONArray data = result.getJSONArray("data");
                if (data == null || data.isEmpty()) {
                    throw new RuntimeException("API返回的data为空");
                }

                JSONObject imageData = data.getJSONObject(0);
                String b64Json = imageData.getString("b64_json");
                if (b64Json == null) {
                    throw new RuntimeException("API返回的b64_json为空");
                }

                // 将base64解码为字节数组并存储,传递时长信息
                byte[] imageBytes = Base64.getDecoder().decode(b64Json);
                String fileId = uploadImageWithDuration(userId, imageBytes, durationMillis);
                log.debug("图片已存储({}) - fileId: {}, size: {} bytes, duration: {}毫秒", type, fileId, imageBytes.length, durationMillis);
                return fileId;
            }

        } catch (Exception e) {
            log.error("{}失败", type, e);
            throw new RuntimeException(type + "失败: " + e.getMessage(), e);
        }
    }

    /**
     * 上传图片并设置时长
     *
     * @param userId 用户ID
     * @param imageBytes 图片字节数组
     * @param durationMillis 持续时长(毫秒)
     * @return 文件ID
     */
    private String uploadImageWithDuration(String userId, byte[] imageBytes, Integer durationMillis) {
        if (durationMillis == null) {
            // 如果没有指定时长,使用简化版上传
            return fileService.uploadFile(userId, imageBytes, com.storycraft.common.AttachmentType.FILE_TYPE_IMAGE);
        } else {
            // 有时长时,使用完整版上传,直接传递duration(已经是毫秒)
            com.storycraft.web.dto.file.UploadFileDto dto = com.storycraft.web.dto.file.UploadFileDto.builder()
                    .userId(userId)
                    .fileBytes(imageBytes)
                    .fileName("generated_image_" + System.currentTimeMillis() + ".png")
                    .fileType(com.storycraft.common.AttachmentType.FILE_TYPE_IMAGE)
                    .attachmentType(com.storycraft.common.AttachmentType.TYPE_STORYBOARD_IMAGE)
                    .duration((long) durationMillis)  // 直接使用毫秒,无需转换
                    .build();
            return fileService.uploadFile(dto);
        }
    }

    /**
     * 批量生成图片
     *
     * @param prompt 提示词
     * @param count 生成数量
     * @return 图片URL列表
     */
    public List<String> generateImages(String prompt, int count) {
        return generateImages(prompt, count, defaultImageSize, defaultGuidanceScale, true);
    }

    /**
     * 批量生成图片(带参数)
     *
     * @param prompt 提示词
     * @param count 生成数量
     * @param size 图片尺寸
     * @param guidanceScale 引导强度
     * @param watermark 是否添加水印
     * @return 图片URL列表
     */
    public List<String> generateImages(String prompt, int count, String size, Double guidanceScale, boolean watermark) {
        long startTime = System.currentTimeMillis();
        log.info("开始批量生成图片 - prompt: {}, count: {}, size: {}", prompt, count, size);

        try {
            // 构建请求体
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", imageModel);
            requestBody.put("prompt", prompt);
            requestBody.put("n", count);
            requestBody.put("size", size);
//            requestBody.put("guidance_scale", guidanceScale);
            requestBody.put("watermark", watermark);

            // 创建HTTP请求
            Request request = new Request.Builder()
                    .url(IMAGE_GENERATE_URL)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(requestBody.toJSONString(), JSON_MEDIA_TYPE))
                    .build();

            // 执行请求
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "";
                    log.error("批量图片生成失败 - code: {}, body: {}", response.code(), errorBody);
                    throw new IOException("批量图片生成失败: HTTP " + response.code() + ", " + errorBody);
                }

                String responseBody = response.body().string();
                JSONObject result = JSON.parseObject(responseBody);

                // 提取图片URL列表
                List<String> imageUrls = new ArrayList<>();
                JSONArray data = result.getJSONArray("data");
                if (data != null) {
                    for (int i = 0; i < data.size(); i++) {
                        JSONObject imageData = data.getJSONObject(i);
                        String url = imageData.getString("url");
                        if (url != null) {
                            imageUrls.add(url);
                        }
                    }
                }

                long endTime = System.currentTimeMillis();
                long duration = endTime - startTime;
                log.info("批量图片生成成功 - 数量: {}, 耗时: {} ms ({} s), URLs: {}",
                        imageUrls.size(), duration, String.format("%.2f", duration / 1000.0), imageUrls);
                return imageUrls;
            }

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            log.error("批量生成图片失败 - prompt: {}, count: {}, 耗时: {} ms", prompt, count, duration, e);
            throw new RuntimeException("批量生成图片失败: " + e.getMessage(), e);
        }
    }
}
