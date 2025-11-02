package com.storycraft.service.impl;

import com.storycraft.common.AttachmentType;
import com.storycraft.domain.ChatHistoryDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.remote.volcengine.service.VolcengineVideoService;
import com.storycraft.service.AsyncVideoGenerationService;
import com.storycraft.util.video.FFmpegUtil;
import com.storycraft.web.dto.ai.GenerateVideoReq;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

/**
 * 异步视频生成服务实现类
 *
 * @author szzj
 * @date 2025/10/09
 */
@Slf4j
@Service
@AllArgsConstructor
public class AsyncVideoGenerationServiceImpl implements AsyncVideoGenerationService {

    private final FileService fileService;
    private final VolcengineVideoService volcengineVideoService;
    private final SceneRepository sceneRepository;
    private final com.storycraft.common.FileUrlGenerator fileUrlGenerator;
    private final com.storycraft.service.ChatHistoryService chatHistoryService;
    private final com.storycraft.mapper.ChatHistoryMapper chatHistoryMapper;
    private final com.storycraft.mapper.AttachmentMapper attachmentMapper;
    private final com.storycraft.service.LlmCallRecordService llmCallRecordService;

    // 内存任务状态管理（生产环境应使用Redis）
    private static final java.util.Map<Long, VideoTaskStatus> taskStatusMap = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 视频任务状态
     */
    public static class VideoTaskStatus {
        public String status;  // PROCESSING, COMPLETED, FAILED
        public String fileId;
        public String coverFileId;
        public String errorMessage;
        public Long chatHistoryId;  // 聊天历史ID（成功后创建）
    }

    /**
     * 查询任务状态
     */
    public static VideoTaskStatus getTaskStatus(Long taskId) {
        return taskStatusMap.get(taskId);
    }

    @Async
    @Override
    public void generateVideoAsync(Long taskId, GenerateVideoReq req) {
        long startTime = System.currentTimeMillis();

        // 初始化任务状态
        VideoTaskStatus taskStatus = new VideoTaskStatus();
        taskStatus.status = "PROCESSING";
        taskStatusMap.put(taskId, taskStatus);

        try {
            log.info("开始异步生成视频任务 - taskId: {}, sceneId: {}", taskId, req.getSceneId());

            // 1. 查询场景获取userId
            Long sceneId = Long.parseLong(req.getSceneId());
            SceneDO scene = sceneRepository.getById(sceneId);
            if (scene == null) {
                throw new IllegalArgumentException("场景不存在，sceneId: " + req.getSceneId());
            }
            String userId = scene.getUserId();
            if (userId == null || userId.isEmpty()) {
                throw new IllegalArgumentException("场景的userId为空，sceneId: " + req.getSceneId());
            }
            log.info("从场景获取userId - sceneId: {}, userId: {}", req.getSceneId(), userId);


            // 2. 调用火山引擎生成视频
            long videoGenStartTime = System.currentTimeMillis();
            String videoUrl;

            String prompt = req.getUserMessage() != null ? req.getUserMessage() : "生成视频";
            String modelName = req.getLlmName();
            String resolution = req.getResolution();
            String ratio = req.getRatio();
            Integer durationMillis = req.getDurationMillis();
            // 将毫秒转换为秒（API期望秒作为单位）
            Integer durationSeconds = durationMillis != null ? (durationMillis / 1000) : null;

            if (Boolean.TRUE.equals(req.getUseImageGeneration())) {
                // 图生视频 - 需要将文件ID转换为Base64 URL
                if (req.getImages() == null || req.getImages().isEmpty()) {
                    throw new IllegalArgumentException("图生视频模式下,图片文件ID列表不能为空");
                }

                String imageAttachmentId = req.getImages().get(0);
                log.info("使用图生视频 - attachmentId: {}, prompt: {}", imageAttachmentId, prompt);

                // 1. 根据attachmentId查询获取S3 objectKey
                com.storycraft.domain.AttachmentDO attachment = attachmentMapper.selectById(Long.parseLong(imageAttachmentId));
                if (attachment == null) {
                    throw new IllegalArgumentException("附件不存在，attachmentId: " + imageAttachmentId);
                }
                String s3ObjectKey = attachment.getFileUrl();
                if (s3ObjectKey == null || s3ObjectKey.isEmpty()) {
                    throw new IllegalArgumentException("附件的file_url为空，attachmentId: " + imageAttachmentId);
                }
                log.info("查询到S3对象键 - attachmentId: {}, objectKey: {}", imageAttachmentId, s3ObjectKey);

                // 2. 从文件服务下载图片
                byte[] imageBytes = fileService.downloadFile(s3ObjectKey);
                log.info("图片下载成功 - objectKey: {}, size: {} bytes", s3ObjectKey, imageBytes.length);

                // 2. 转换为Base64格式的data URL
                String base64Image = java.util.Base64.getEncoder().encodeToString(imageBytes);
                String imageFormat = com.storycraft.common.ImageValidator.getImageFormat(imageBytes);
                String imageDataUrl = String.format("data:image/%s;base64,%s", imageFormat, base64Image);
                log.info("图片已转换为Base64 - format: {}", imageFormat);

                // 3. 调用视频生成服务（传入秒）
                videoUrl = volcengineVideoService.generateVideoFromImage(
                        prompt, imageDataUrl, modelName, resolution, ratio, durationSeconds, null,
                        null, null, null, null, null);
            } else {
                // 文本生成视频（传入秒）
                log.info("使用文本生成视频 - prompt: {}, duration: {}秒", prompt, durationSeconds);
                videoUrl = volcengineVideoService.generateVideoFromText(
                        prompt, modelName, resolution, ratio, durationSeconds, null,
                        null, null, null, null, null);
            }
            long videoGenEndTime = System.currentTimeMillis();
            log.info("视频生成成功 - URL: {}, 视频生成耗时: {} ms ({} s)",
                    videoUrl, videoGenEndTime - videoGenStartTime,
                    String.format("%.2f", (videoGenEndTime - videoGenStartTime) / 1000.0));

            // 3. 下载视频
            long downloadStartTime = System.currentTimeMillis();
            byte[] videoBytes = downloadVideoFromUrl(videoUrl);
            long downloadEndTime = System.currentTimeMillis();
            log.info("视频下载完成 - 大小: {} bytes, 下载耗时: {} ms ({} s)",
                    videoBytes.length, downloadEndTime - downloadStartTime,
                    String.format("%.2f", (downloadEndTime - downloadStartTime) / 1000.0));

            // 4. 上传到 S3 文件服务,传递时长信息
            long uploadStartTime = System.currentTimeMillis();
            String uploadedFileId;
            if (durationMillis != null) {
                // 使用完整版上传,包含时长信息(已经是毫秒,无需转换)
                com.storycraft.web.dto.file.UploadFileDto uploadDto = com.storycraft.web.dto.file.UploadFileDto.builder()
                        .userId(userId)  // 使用查询到的userId
                        .fileBytes(videoBytes)
                        .fileName("generated_video_" + System.currentTimeMillis() + ".mp4")
                        .fileType(AttachmentType.FILE_TYPE_VIDEO)
                        .attachmentType(AttachmentType.TYPE_STORYBOARD_VIDEO)
                        .duration((long) durationMillis)  // 直接使用毫秒,无需转换
                        .build();
                uploadedFileId = fileService.uploadFile(uploadDto);
            } else {
                // 未指定时长,使用简化版上传
                uploadedFileId = fileService.uploadFile(userId, videoBytes, AttachmentType.FILE_TYPE_VIDEO);  // 使用查询到的userId
            }
            long uploadEndTime = System.currentTimeMillis();
            log.info("视频上传成功 - 文件ID: {}, duration: {}毫秒, 上传耗时: {} ms ({} s)",
                    uploadedFileId, durationMillis, uploadEndTime - uploadStartTime,
                    String.format("%.2f", (uploadEndTime - uploadStartTime) / 1000.0));

            // 5. 截取视频首帧作为封面
            String coverFileId = null;
            try {
                log.info("开始截取视频首帧作为封面 - videoFileId: {}", uploadedFileId);

                // 5.1 截取视频首帧
                byte[] coverImageBytes = FFmpegUtil.extractFirstFrameBytes(videoBytes);
                log.info("视频首帧截取成功 - size: {} bytes", coverImageBytes.length);

                // 5.2 上传首帧到文件服务
                coverFileId = fileService.uploadFile(userId, coverImageBytes, AttachmentType.FILE_TYPE_IMAGE);
                log.info("视频封面上传成功 - coverFileId: {}", coverFileId);

            } catch (Exception e) {
                log.error("截取或上传视频封面失败 - videoFileId: {}", uploadedFileId, e);
                // 封面提取失败不影响视频生成流程，继续执行
            }

            // 6. 只有生成成功后，才保存聊天对（用户问题+AI回答）
            String userQuestion = req.getUserMessage() != null ? req.getUserMessage() : ("生成视频 - sceneId: " + req.getSceneId());
            String aiAnswer = "视频生成成功";
            String fileListJson = "[\"" + uploadedFileId + "\"]";

            try {
                // 保存聊天对到数据库
                ChatHistoryDO userQuestionHistory = new ChatHistoryDO();
                userQuestionHistory.setUserId(userId);
                userQuestionHistory.setSceneId(sceneId);
                userQuestionHistory.setType("USER_QUESTION");
                userQuestionHistory.setMessageType("TEXT");
                userQuestionHistory.setChatScene("VIDEO");
                userQuestionHistory.setContent(userQuestion);
                userQuestionHistory.setFileList(null);
                java.time.LocalDateTime now = java.time.LocalDateTime.now();
                userQuestionHistory.setSendTime(now);
                userQuestionHistory.setCreateTime(now);
                userQuestionHistory.setUpdateTime(now);
                chatHistoryMapper.insert(userQuestionHistory);

                // 保存AI回答
                ChatHistoryDO aiAnswerHistory = new ChatHistoryDO();
                aiAnswerHistory.setUserId(userId);
                aiAnswerHistory.setSceneId(sceneId);
                aiAnswerHistory.setType("AI_ANSWER");
                aiAnswerHistory.setMessageType("FILE");
                aiAnswerHistory.setChatScene("VIDEO");
                aiAnswerHistory.setUserPrompt(userQuestion);
                aiAnswerHistory.setContent(aiAnswer);
                aiAnswerHistory.setFileList(fileListJson);
                aiAnswerHistory.setCover(coverFileId);  // 设置封面
                aiAnswerHistory.setSendTime(now);
                aiAnswerHistory.setCreateTime(now);
                aiAnswerHistory.setUpdateTime(now);
                chatHistoryMapper.insert(aiAnswerHistory);

                log.info("保存聊天对成功 - userId: {}, sceneId: {}, fileId: {}, coverFileId: {}",
                        userId, sceneId, uploadedFileId, coverFileId);

                // 保存chatHistoryId到任务状态
                taskStatus.chatHistoryId = aiAnswerHistory.getId();
            } catch (Exception e) {
                log.error("保存聊天对失败 - userId: {}, sceneId: {}", userId, sceneId, e);
            }

            // 7. 更新任务状态为成功
            taskStatus.status = "COMPLETED";
            taskStatus.fileId = uploadedFileId;
            taskStatus.coverFileId = coverFileId;

            String downloadUrl = fileUrlGenerator.generateDownloadUrl(uploadedFileId);
            log.info("视频文件下载链接: {}", downloadUrl);

            long endTime = System.currentTimeMillis();
            long totalDuration = endTime - startTime;

            // 8. 记录 LLM 调用成功
            llmCallRecordService.recordSuccess(
                    userId,
                    null,  // seriesId
                    null,  // episodeId
                    sceneId,
                    null,  // storyboardId
                    modelName != null ? modelName : "volcengine-video",
                    prompt,
                    "视频生成成功",
                    uploadedFileId,  // responseFileId
                    totalDuration,
                    null,  // inputTokens
                    null,  // outputTokens
                    null,  // totalCost
                    "VIDEO_GENERATION"  // callSource
            );

            log.info("视频生成任务完成 - taskId: {}, 文件ID: {}, 总耗时: {} ms ({} s)",
                    taskId, uploadedFileId, totalDuration, String.format("%.2f", totalDuration / 1000.0));

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long totalDuration = endTime - startTime;

            // 更新任务状态为失败（不保存聊天记录）
            taskStatus.status = "FAILED";
            taskStatus.errorMessage = e.getMessage();

            // 记录 LLM 调用失败
            try {
                Long sceneId = Long.parseLong(req.getSceneId());
                SceneDO scene = sceneRepository.getById(sceneId);
                if (scene != null && scene.getUserId() != null) {
                    llmCallRecordService.recordFailure(
                            scene.getUserId(),
                            null,  // seriesId
                            null,  // episodeId
                            sceneId,
                            null,  // storyboardId
                            req.getLlmName() != null ? req.getLlmName() : "volcengine-video",
                            req.getUserMessage() != null ? req.getUserMessage() : "生成视频",
                            e.getMessage(),
                            totalDuration,
                            "VIDEO_GENERATION"  // callSource
                    );
                }
            } catch (Exception recordError) {
                log.error("记录视频生成失败日志时出错", recordError);
            }

            log.error("视频生成失败 - taskId: {}, sceneId: {}, 耗时: {} ms, error: {}",
                    taskId, req.getSceneId(), totalDuration, e.getMessage(), e);
        }
    }


    /**
     * 从URL下载视频
     *
     * @param videoUrl 视频URL
     * @return 视频字节数组
     */
    private byte[] downloadVideoFromUrl(String videoUrl) {
        try {
            log.info("开始下载视频 - URL: {}", videoUrl);
            URL url = new URL(videoUrl);
            try (InputStream inputStream = url.openStream()) {
                byte[] videoBytes = inputStream.readAllBytes();
                log.info("视频下载完成 - 大小: {} bytes", videoBytes.length);
                return videoBytes;
            }
        } catch (IOException e) {
            log.error("视频下载失败 - URL: {}", videoUrl, e);
            throw new RuntimeException("视频下载失败: " + e.getMessage(), e);
        }
    }
}
