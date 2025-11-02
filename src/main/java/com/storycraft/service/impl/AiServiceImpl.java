package com.storycraft.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.storycraft.common.DialogueTextUtils;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.common.GenerationStatus;
import com.storycraft.domain.ChatHistoryDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.mapper.ChatHistoryMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.remote.minimax.service.MinimaxTtsService;
import com.storycraft.remote.vidu.service.ViduAiService;
import com.storycraft.remote.volcengine.service.VolcengineImageService;
import com.storycraft.service.*;
import com.storycraft.web.dto.ai.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * AI服务实现类
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@Service
public class AiServiceImpl implements AiService {

    private final FileService fileService;
    private final VolcengineImageService volcengineImageService;
    private final MinimaxTtsService minimaxTtsService;
    private final AsyncVideoGenerationService asyncVideoGenerationService;
    private final ViduAiService viduAiService;
    private final FileUrlGenerator fileUrlGenerator;
    private final VoiceResourceService voiceResourceService;
    private final DubbingResourceService dubbingResourceService;
    private final BgmResourceService bgmResourceService;
    private final AsyncDubbingGenerationService asyncDubbingGenerationService;
    private final SceneRepository sceneRepository;
    private final ChatHistoryService chatHistoryService;
    private final ChatHistoryMapper chatHistoryMapper;
    private final AttachmentMapper attachmentMapper;
    private final LlmCallRecordService llmCallRecordService;
    private final com.storycraft.mapper.SubtitleContentMapper subtitleContentMapper;

    @Value("${bgm.model-id}")
    private String bgmModelId;

    public AiServiceImpl(AttachmentMapper attachmentMapper,
                         FileService fileService,
                         ChatHistoryMapper chatHistoryMapper,
                         VolcengineImageService volcengineImageService,
                         MinimaxTtsService minimaxTtsService,
                         AsyncVideoGenerationService asyncVideoGenerationService,
                         ViduAiService viduAiService,
                         FileUrlGenerator fileUrlGenerator,
                         VoiceResourceService voiceResourceService,
                         DubbingResourceService dubbingResourceService,
                         BgmResourceService bgmResourceService,
                         AsyncDubbingGenerationService asyncDubbingGenerationService,
                         SceneRepository sceneRepository,
                         ChatHistoryService chatHistoryService,
                         LlmCallRecordService llmCallRecordService,
                         com.storycraft.mapper.SubtitleContentMapper subtitleContentMapper) {
        this.attachmentMapper = attachmentMapper;
        this.fileService = fileService;
        this.chatHistoryMapper = chatHistoryMapper;
        this.volcengineImageService = volcengineImageService;
        this.minimaxTtsService = minimaxTtsService;
        this.asyncVideoGenerationService = asyncVideoGenerationService;
        this.fileUrlGenerator = fileUrlGenerator;
        this.viduAiService = viduAiService;
        this.voiceResourceService = voiceResourceService;
        this.dubbingResourceService = dubbingResourceService;
        this.bgmResourceService = bgmResourceService;
        this.asyncDubbingGenerationService = asyncDubbingGenerationService;
        this.sceneRepository = sceneRepository;
        this.chatHistoryService = chatHistoryService;
        this.llmCallRecordService = llmCallRecordService;
        this.subtitleContentMapper = subtitleContentMapper;
    }

    @Override
    public List<String> generateImage(GenerateImageReq req) {
        log.info("开始生成图片(文生图) - sceneId: {}, prompt: {}, model: {}, count: {}, duration: {}毫秒",
                req.getSceneId(), req.getUserInput(), req.getLlmName(),
                req.getImageCount() != null ? req.getImageCount() : 4, req.getDurationMillis());

        long startTime = System.currentTimeMillis();
        String userId = null;
        String prompt = null;
        String model = null;

        try {
            // 1. 查询场景获取userId
            SceneDO scene = sceneRepository.getById(req.getSceneId());
            if (scene == null) {
                throw new IllegalArgumentException("场景不存在，sceneId: " + req.getSceneId());
            }
            userId = scene.getUserId();
            if (userId == null || userId.isEmpty()) {
                throw new IllegalArgumentException("场景的userId为空，sceneId: " + req.getSceneId());
            }

            log.info("从场景获取userId - sceneId: {}, userId: {}", req.getSceneId(), userId);

            // 2. 生成图片
            prompt = req.getUserInput() != null ? req.getUserInput() : "生成图片";
            model = req.getLlmName();
            Integer count = req.getImageCount() != null ? req.getImageCount() : 4;  // 使用用户指定数量，默认4张
            Integer durationMillis = req.getDurationMillis();  // 时长(毫秒)
            String imageSize = "1080x1920";  // 图片尺寸，默认9:16比例

            List<String> fileIds = volcengineImageService.generateImage(
                    prompt,
                    model,
                    imageSize,  // 使用用户输入的尺寸
                    2.5,
                    false,
                    count,
                    userId,
                    durationMillis  // 传递时长参数
            );

            log.info("图片生成成功(文生图) - 数量: {}, fileIds: {}", fileIds.size(), fileIds);

            // 3. 将fileId转换为下载URL
            List<String> downloadUrls = new java.util.ArrayList<>();
            for (String fileId : fileIds) {
                String downloadUrl = fileUrlGenerator.generateDownloadUrl(fileId);
                downloadUrls.add(downloadUrl);
            }

            log.info("图片下载链接生成成功 - 数量: {}", downloadUrls.size());

            // 4. 只有生成成功后，才保存聊天对（用户问题+AI回答）
            String userQuestion = req.getUserInput() != null ? req.getUserInput() : "生成图片";
            String aiAnswer = String.format("生成了%d张图片", downloadUrls.size());
            String fileListJson = toJsonArray(fileIds);
            chatHistoryService.saveChatPair(userId, req.getSceneId(), "IMAGE", userQuestion, aiAnswer, fileListJson, userQuestion);

            // 5. 记录 LLM 调用成功
            long durationMs = System.currentTimeMillis() - startTime;
            llmCallRecordService.recordSuccess(
                    userId,
                    null,  // seriesId
                    null,  // episodeId
                    req.getSceneId(),
                    null,  // storyboardId
                    model != null ? model : "volcengine-image",
                    prompt,
                    String.format("生成了%d张图片", fileIds.size()),
                    toJsonArray(fileIds),  // responseFileId (文件ID列表)
                    durationMs,
                    null,  // inputTokens
                    null,  // outputTokens
                    null,  // totalCost
                    "IMAGE_GENERATION"  // callSource
            );

            return downloadUrls;

        } catch (Exception e) {
            // 记录 LLM 调用失败
            long durationMs = System.currentTimeMillis() - startTime;
            if (userId != null) {
                llmCallRecordService.recordFailure(
                        userId,
                        null,  // seriesId
                        null,  // episodeId
                        req.getSceneId(),
                        null,  // storyboardId
                        model != null ? model : "volcengine-image",
                        prompt != null ? prompt : req.getUserInput(),
                        e.getMessage(),
                        durationMs,
                        "IMAGE_GENERATION"  // callSource
                );
            }

            log.error("图片生成失败(文生图) - sceneId: {}", req.getSceneId(), e);
            throw new RuntimeException("图片生成失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> image2Image(Image2ImageReq req) {
        log.info("开始图生图 - sceneId: {}, prompt: {}, model: {}, count: {}, sourceFileIds: {}",
                req.getSceneId(), req.getUserInput(), req.getLlmName(),
                req.getImageCount() != null ? req.getImageCount() : 4, req.getSourceFileIds());

        long startTime = System.currentTimeMillis();
        String userId = null;
        String prompt = null;
        String model = null;

        try {
            // 1. 查询场景获取userId
            SceneDO scene = sceneRepository.getById(req.getSceneId());
            if (scene == null) {
                throw new IllegalArgumentException("场景不存在，sceneId: " + req.getSceneId());
            }
            userId = scene.getUserId();
            if (userId == null || userId.isEmpty()) {
                throw new IllegalArgumentException("场景的userId为空，sceneId: " + req.getSceneId());
            }

            log.info("从场景获取userId - sceneId: {}, userId: {}", req.getSceneId(), userId);

            // 2. 图生图
            prompt = req.getUserInput() != null ? req.getUserInput() : "图生图";
            model = req.getLlmName();
            List<String> sourceFileIds = req.getSourceFileIds();
            Integer count = req.getImageCount() != null ? req.getImageCount() : 4;  // 使用用户指定数量，默认4张
            String imageSize = req.getImageSize() != null ? req.getImageSize() : "1080×1920";  // 图片尺寸，默认9:16比例

            // 校验源图片列表
            if (sourceFileIds == null || sourceFileIds.isEmpty()) {
                throw new IllegalArgumentException("源图片文件ID列表不能为空");
            }

            List<String> fileIds = volcengineImageService.image2Image(
                    prompt,
                    model,
                    sourceFileIds,
                    imageSize,  // 使用用户输入的尺寸
                    2.5,
                    false,
                    count,
                    userId
            );

            log.info("图生图成功 - 数量: {}, fileIds: {}", fileIds.size(), fileIds);

            // 3. 将fileId转换为下载URL
            List<String> downloadUrls = new java.util.ArrayList<>();
            for (String fileId : fileIds) {
                String downloadUrl = fileUrlGenerator.generateDownloadUrl(fileId);
                downloadUrls.add(downloadUrl);
            }

            log.info("图生图下载链接生成成功 - 数量: {}", downloadUrls.size());

            // 4. 只有生成成功后，才保存聊天对（用户问题+AI回答）
            String userQuestion = req.getUserInput() != null ? req.getUserInput() : "图生图";
            String aiAnswer = String.format("生成了%d张图片", downloadUrls.size());
            String fileListJson = toJsonArray(fileIds);
            chatHistoryService.saveChatPair(userId, req.getSceneId(), "IMAGE", userQuestion, aiAnswer, fileListJson, userQuestion);

            // 5. 记录 LLM 调用成功
            long durationMs = System.currentTimeMillis() - startTime;
            llmCallRecordService.recordSuccess(
                    userId,
                    null,  // seriesId
                    null,  // episodeId
                    req.getSceneId(),
                    null,  // storyboardId
                    model != null ? model : "volcengine-image2image",
                    prompt,
                    String.format("生成了%d张图片", fileIds.size()),
                    toJsonArray(fileIds),  // responseFileId (文件ID列表)
                    durationMs,
                    null,  // inputTokens
                    null,  // outputTokens
                    null,  // totalCost
                    "IMAGE2IMAGE_GENERATION"  // callSource
            );

            return downloadUrls;

        } catch (Exception e) {
            // 记录 LLM 调用失败
            long durationMs = System.currentTimeMillis() - startTime;
            if (userId != null) {
                llmCallRecordService.recordFailure(
                        userId,
                        null,  // seriesId
                        null,  // episodeId
                        req.getSceneId(),
                        null,  // storyboardId
                        model != null ? model : "volcengine-image2image",
                        prompt != null ? prompt : req.getUserInput(),
                        e.getMessage(),
                        durationMs,
                        "IMAGE2IMAGE_GENERATION"  // callSource
                );
            }

            log.error("图生图失败 - sceneId: {}, sourceFileIds: {}", req.getSceneId(), req.getSourceFileIds(), e);
            throw new RuntimeException("图生图失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Long generateVideo(GenerateVideoReq req) {
        log.info("开始异步生成视频 - sceneId: {}, duration: {}毫秒", req.getSceneId(), req.getDurationMillis());

        try {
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

            // 2. 验证时长不超过90000毫秒
            if (req.getDurationMillis() != null && req.getDurationMillis() > 12000) {
                throw new IllegalArgumentException("视频时长不能超过12000毫秒,当前: " + req.getDurationMillis() + "毫秒");
            }

            // 3. 生成任务ID
            Long taskId = System.currentTimeMillis();
            log.info("生成视频任务ID - taskId: {}", taskId);

            // 4. 异步执行视频生成任务
            // 注意：只有视频生成成功后，才会保存聊天对（在异步任务中处理）
            asyncVideoGenerationService.generateVideoAsync(taskId, req);

            // 5. 立即返回任务ID
            return taskId;

        } catch (NumberFormatException e) {
            log.error("场景ID格式错误 - sceneId: {}", req.getSceneId(), e);
            throw new IllegalArgumentException("场景ID格式错误: " + req.getSceneId());
        } catch (Exception e) {
            log.error("视频生成失败 - sceneId: {}", req.getSceneId(), e);
            throw new RuntimeException("视频生成失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> generateBGM(GenerateBGMReq req) {
        log.info("开始生成背景音乐 - userId: {}, prompt: {}, style: {}, subtitleContentId: {}",
                req.getUserId(), req.getUserInput(), req.getStyle(), req.getSubtitleContentId());

        long startTime = System.currentTimeMillis();
        String userId = req.getUserId();
        String prompt = null;

        try {
            log.info("使用用户ID生成背景音乐 - userId: {}", userId);

            // 1. 从subtitle_content表获取时间轴信息（如果提供了subtitleContentId）
            Long bgmStartTime = null;
            Long bgmEndTime = null;
            if (req.getSubtitleContentId() != null) {
                com.storycraft.domain.SubtitleContentDO subtitleContent =
                        subtitleContentMapper.selectById(req.getSubtitleContentId());
                if (subtitleContent != null) {
                    bgmStartTime = subtitleContent.getStartTime();
                    bgmEndTime = subtitleContent.getEndTime();
                    log.info("从subtitle_content获取时间轴 - subtitleContentId: {}, startTime: {}, endTime: {}",
                            req.getSubtitleContentId(), bgmStartTime, bgmEndTime);
                } else {
                    log.warn("subtitle_content记录不存在 - subtitleContentId: {}", req.getSubtitleContentId());
                }
            }

            // 2. 构建提示词
            prompt = buildBGMPrompt(req);

            // 3. 调用 Vidu AI 生成背景音乐（默认10秒）
            String audioUrl = viduAiService.generateBGM(prompt, 10);
            log.info("背景音乐生成成功 - audioUrl: {}", audioUrl);

            // 4. 下载音频文件
            byte[] audioBytes = fileService.downloadFileFromUrl(audioUrl);
            log.info("背景音乐下载成功 - size: {} bytes", audioBytes.length);

            // 5. 上传到文件服务
            String fileId = fileService.uploadFile(userId, audioBytes, com.storycraft.common.AttachmentType.FILE_TYPE_AUDIO);
            log.info("背景音乐上传成功 - fileId: {}", fileId);

            // 6. 创建BGM资源记录（使用从subtitle_content获取的时间轴）
            bgmResourceService.createBgmResource(
                    userId,            // 用户ID
                    req.getSeriesId(), // 系列ID
                    fileId,            // 文件ID
                    prompt,            // 生成提示词
                    req.getStyle(),    // 风格
                    null,              // mood 情绪（可选）
                    audioBytes,        // 音频字节数组（用于解析时长）
                    0,                 // loopEnabled: 默认不循环
                    1.0,               // volume: 默认音量1.0
                    null,              // fadeIn: 淡入时长（可选）
                    null,              // fadeOut: 淡出时长（可选）
                    bgmStartTime,      // startTime: 从subtitle_content获取（可选）
                    bgmEndTime         // endTime: 从subtitle_content获取（可选）
            );

            // 7. 只有生成成功后，才保存聊天对（用户问题+AI回答）
            String userQuestion = req.getUserInput() != null ? req.getUserInput() : "生成背景音乐";
            String aiAnswer = "背景音乐生成成功";
            String fileListJson = toJsonArray(List.of(fileId));
            chatHistoryService.saveChatPair(userId, null, "BGM", userQuestion, aiAnswer, fileListJson, userQuestion);

            // 8. 记录 LLM 调用成功
            long durationMs = System.currentTimeMillis() - startTime;
            llmCallRecordService.recordSuccess(
                    userId,
                    req.getSeriesId(),
                    null,  // episodeId
                    null,  // sceneId
                    null,  // storyboardId
                    "vidu-bgm",
                    prompt,
                    "背景音乐生成成功",
                    fileId,  // responseFileId
                    durationMs,
                    null,  // inputTokens
                    null,  // outputTokens
                    null,  // totalCost
                    "BGM_GENERATION"  // callSource
            );

            return List.of(fileId);

        } catch (Exception e) {
            // 记录 LLM 调用失败
            long durationMs = System.currentTimeMillis() - startTime;
            llmCallRecordService.recordFailure(
                    userId,
                    req.getSeriesId(),
                    null,  // episodeId
                    null,  // sceneId
                    null,  // storyboardId
                    "vidu-bgm",
                    prompt != null ? prompt : (req.getUserInput() != null ? req.getUserInput() : "生成背景音乐"),
                    e.getMessage(),
                    durationMs,
                    "BGM_GENERATION"  // callSource
            );

            log.error("生成背景音乐失败 - userId: {}", req.getUserId(), e);
            throw new RuntimeException("生成背景音乐失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建背景音乐提示词
     */
    private String buildBGMPrompt(GenerateBGMReq req) {
        StringBuilder prompt = new StringBuilder();

        // 添加用户提示词
        if (req.getUserInput() != null && !req.getUserInput().isEmpty()) {
            prompt.append(req.getUserInput());
        } else {
            prompt.append("背景音乐");
        }

        // 添加风格描述
        if (req.getStyle() != null && !req.getStyle().isEmpty()) {
            prompt.append(", ").append(req.getStyle()).append(" style");
        }

        return prompt.toString();
    }

    @Override
    public List<String> generateActorLines(GenerateActorLinesReq req) {
        log.info("开始生成演员台词 - episodeSceneId: {}, sceneId: {}, speaker: {}, emotion: {}",
                req.getEpisodeSceneId(), req.getSceneId(), req.getSpeaker(), req.getEmotion());

        long startTime = System.currentTimeMillis();
        String userId = req.getEpisodeSceneId(); // 默认使用episodeSceneId
        String text = null;
        String voiceId = null;

        try {
            // 获取台词文本
            text = req.getUserInput();
            if (text == null || text.isEmpty()) {
                throw new IllegalArgumentException("台词文本不能为空");
            }

            // 去除角色名称前缀（例如："陆明远：这是台词" -> "这是台词"）
            String textForTTS = DialogueTextUtils.removeRolePrefix(text);
            if (textForTTS.isEmpty()) {
                throw new IllegalArgumentException("去除角色前缀后台词内容为空，原文本: " + text);
            }

            log.info("台词文本处理 - 原文本: {}, TTS文本: {}", text, textForTTS);

            // 获取userId（如果提供了sceneId）
            if (req.getSceneId() != null) {
                SceneDO scene = sceneRepository.getById(req.getSceneId());
                if (scene != null && scene.getUserId() != null) {
                    userId = scene.getUserId();
                }
            }

            // 根据 speaker 映射到 MiniMax 的 voice_id
            voiceId = mapSpeakerToVoiceId(req.getSpeaker());

            // 调用 MiniMax TTS 服务生成语音（使用去除角色前缀后的文本）
            byte[] audioBytes = minimaxTtsService.generateActorLines(
                    textForTTS,  // 使用去除角色前缀后的文本
                    voiceId,
                    req.getSpeed(),
                    req.getPitch(),
                    req.getVolume(),
                    req.getEmotion()
            );

            // 上传音频文件到 S3
            String fileId = fileService.uploadFile(req.getEpisodeSceneId(), audioBytes, com.storycraft.common.AttachmentType.FILE_TYPE_AUDIO);
            log.info("台词音频上传成功 - fileId: {}", fileId);

            // 创建音色资源和配音资源记录（如果提供了sceneId）
            if (req.getSceneId() != null) {
                // 1. 创建或获取音色资源
                String returnedVoiceId = voiceResourceService.createOrGetVoiceResource(
                        voiceId,          // TTS服务的音色ID
                        req.getSpeaker(), // 音色名称（角色名称）
                        null,             // 音色描述
                        "SYSTEM",         // 音色来源：系统预设音色
                        null,             // 父音色ID
                        null,             // 试听音频ID
                        req.getEpisodeSceneId(), // 用户ID
                        null              // 系列ID
                );

                // 2. 创建配音资源记录
                dubbingResourceService.createDubbingResource(
                        req.getSceneId(), // 场景ID
                        null,             // 字幕ID（可选）
                        returnedVoiceId,  // 音色ID
                        fileId,           // 文件ID
                        req.getSpeaker(), // 角色名称
                        text,             // 台词文本
                        audioBytes,       // 音频字节数组（用于解析时长）
                        req.getSpeed(),   // 语速
                        req.getPitch(),   // 音调
                        req.getVolume(),  // 音量
                        req.getEmotion()  // 情绪
                );
            }

            // 只有生成成功后，才保存聊天对（用户问题+AI回答，保存原始文本）
            String userQuestion = text;
            String aiAnswer = "演员台词生成成功";
            String fileListJson = toJsonArray(List.of(fileId));
            chatHistoryService.saveChatPair(userId, req.getSceneId(), "AUDIO", userQuestion, aiAnswer, fileListJson, userQuestion);

            // 记录 LLM 调用成功
            long durationMs = System.currentTimeMillis() - startTime;
            llmCallRecordService.recordSuccess(
                    userId,
                    null,  // seriesId
                    null,  // episodeId
                    req.getSceneId(),
                    null,  // storyboardId
                    "minimax-tts-" + voiceId,
                    text,
                    "演员台词生成成功",
                    fileId,  // responseFileId
                    durationMs,
                    null,  // inputTokens
                    null,  // outputTokens
                    null,  // totalCost
                    "ACTOR_LINES_GENERATION"  // callSource
            );

            // 返回文件ID列表
            return List.of(fileId);

        } catch (Exception e) {
            // 记录 LLM 调用失败
            long durationMs = System.currentTimeMillis() - startTime;
            llmCallRecordService.recordFailure(
                    userId,
                    null,  // seriesId
                    null,  // episodeId
                    req.getSceneId(),
                    null,  // storyboardId
                    voiceId != null ? ("minimax-tts-" + voiceId) : "minimax-tts",
                    text != null ? text : req.getUserInput(),
                    e.getMessage(),
                    durationMs,
                    "ACTOR_LINES_GENERATION"  // callSource
            );

            log.error("生成演员台词失败 - episodeSceneId: {}", req.getEpisodeSceneId(), e);
            throw new RuntimeException("生成演员台词失败: " + e.getMessage(), e);
        }
    }

    /**
     * 将 speaker 映射到 MiniMax 的 voice_id
     *
     * @param speaker 角色类型（中年人、老年人、女孩、男孩等）
     * @return MiniMax voice_id
     */
    private String mapSpeakerToVoiceId(String speaker) {
        if (speaker == null || speaker.isEmpty()) {
            return "male-qn-qingse"; // 默认音色
        }

        // 根据 speaker 映射到对应的音色ID
        // 注意：这些音色ID需要根据 MiniMax 实际支持的音色进行调整
        switch (speaker) {
            case "男孩":
                return "male-qn-qingse";
            case "女孩":
                return "female-shaonv";
            case "中年人":
                return "male-qn-jingying";
            case "老年人":
                return "male-qn-laonian";
            default:
                log.warn("未知的 speaker 类型: {}, 使用默认音色", speaker);
                return "male-qn-qingse";
        }
    }

    @Override
    public VideoProgressResp queryVideoProgress(VideoProgressReq req) {
        Long taskId = req.getFileId();
        log.info("查询视频生成进度 - taskId: {}", taskId);

        // 从任务状态管理器获取状态
        AsyncVideoGenerationServiceImpl.VideoTaskStatus taskStatus =
                AsyncVideoGenerationServiceImpl.getTaskStatus(taskId);

        VideoProgressResp resp = new VideoProgressResp();

        if (taskStatus == null) {
            // 任务不存在，可能已过期或无效
            resp.setStatus("NOT_FOUND");
            resp.setErrorMessage("任务不存在或已过期");
            return resp;
        }

        resp.setStatus(taskStatus.status);

        if ("COMPLETED".equals(taskStatus.status)) {
            // 任务完成
            if (taskStatus.fileId != null) {
                // 查询附件记录
                com.storycraft.domain.AttachmentDO attachment = attachmentMapper.selectById(Long.parseLong(taskStatus.fileId));
                if (attachment != null) {
                    resp.setFileId(attachment.getId());
                    resp.setAttachmentPath(attachment.getFileUrl());
                    String playUrl = fileUrlGenerator.generateDownloadUrl(String.valueOf(attachment.getId()));
                    resp.setPlayUrl(playUrl);
                    log.info("生成视频播放地址 - fileId: {}, playUrl: {}", attachment.getId(), playUrl);
                } else {
                    log.warn("附件不存在 - fileId: {}", taskStatus.fileId);
                }
            }
        } else if ("FAILED".equals(taskStatus.status)) {
            // 任务失败
            resp.setErrorMessage(taskStatus.errorMessage);
        }

        return resp;
    }

    @Override
    public VoiceDesignResp designVoice(VoiceDesignReq req) {
        log.info("开始音色设计 - prompt: {}", req.getPrompt());

        long startTime = System.currentTimeMillis();
        String userId = req.getUserId();
        String prompt = req.getPrompt();
        String voiceId = null;

        try {
            // 参数校验
            if (prompt == null || prompt.isEmpty()) {
                throw new IllegalArgumentException("音色描述不能为空");
            }

            // previewText使用prompt的值
            String previewText = prompt;
            log.info("使用prompt作为previewText - previewText: {}", previewText);

            // 调用 MiniMax Voice Design API
            Map<String, String> result = minimaxTtsService.designVoice(prompt, previewText);
            voiceId = result.get("voiceId");
            String trialAudioHex = result.get("trialAudio");

            // 将 hex 编码的音频转换为字节数组
            byte[] audioBytes = hexStringToByteArray(trialAudioHex);
            log.info("试听音频大小: {} bytes", audioBytes.length);

            // 上传音频文件到文件服务(使用voiceId作为文件名,添加.mp3扩展名)
            String fileName = voiceId + ".mp3";
            String fileId = fileService.uploadFile(voiceId, audioBytes, fileName, com.storycraft.common.AttachmentType.FILE_TYPE_AUDIO);
            log.info("试听音频上传成功 - fileId: {}, fileName: {}", fileId, fileName);

            // 创建音色资源记录（如果提供了userId）
            if (userId != null) {
                voiceResourceService.createOrGetVoiceResource(
                        voiceId,           // TTS服务的音色ID
                        prompt,   // 音色名称（使用用户的音色描述）
                        prompt,   // 音色描述
                        "CUSTOM",          // 音色来源：自定义音色（音色设计生成的）
                        null,              // 父音色ID
                        fileId,            // 试听音频ID
                        userId,    // 用户ID
                        req.getSeriesId()     // 创建者ID
                );
            }

            // 构建响应
            VoiceDesignResp resp = new VoiceDesignResp();
            resp.setFileUrl(fileUrlGenerator.generateDownloadUrl(fileId));

            // 记录 LLM 调用成功
            long durationMs = System.currentTimeMillis() - startTime;
            llmCallRecordService.recordSuccess(
                    userId,
                    req.getSeriesId(),
                    null,  // episodeId
                    null,  // sceneId
                    null,  // storyboardId
                    "minimax-voice-design",
                    prompt,
                    "音色设计成功: " + voiceId,
                    fileId,  // responseFileId
                    durationMs,
                    null,  // inputTokens
                    null,  // outputTokens
                    null,  // totalCost
                    "VOICE_DESIGN"  // callSource
            );

            log.info("音色设计成功 - voiceId: {}, fileId: {}", voiceId, fileId);
            return resp;

        } catch (Exception e) {
            // 记录 LLM 调用失败
            long durationMs = System.currentTimeMillis() - startTime;
            if (userId != null) {
                llmCallRecordService.recordFailure(
                        userId,
                        req.getSeriesId(),
                        null,  // episodeId
                        null,  // sceneId
                        null,  // storyboardId
                        "minimax-voice-design",
                        prompt,
                        e.getMessage(),
                        durationMs,
                        "VOICE_DESIGN"  // callSource
                );
            }

            log.error("音色设计失败 - prompt: {}", req.getPrompt(), e);
            throw new RuntimeException("音色设计失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String generateTTS(GenerateTTSReq req) {
        log.info("开始语音合成 - sceneId: {}, roleName: {}, text: {}, voiceId: {}, speed: {}, volume: {}, pitch: {}, emotion: {}",
                req.getSceneId(), req.getRoleName(), req.getText(), req.getVoiceId(),
                req.getSpeed(), req.getVolume(), req.getPitch(), req.getEmotion());

        try {
            // 参数校验
            if (req.getText() == null || req.getText().isEmpty()) {
                throw new IllegalArgumentException("文本内容不能为空");
            }
            if (req.getVoiceId() == null || req.getVoiceId().isEmpty()) {
                throw new IllegalArgumentException("音色ID不能为空");
            }

            // 去除角色名称前缀（例如："陆明远：这是台词" -> "这是台词"）
            String textForTTS = DialogueTextUtils.removeRolePrefix(req.getText());
            if (textForTTS.isEmpty()) {
                throw new IllegalArgumentException("去除角色前缀后文本内容为空，原文本: " + req.getText());
            }

            log.info("语音合成文本处理 - 原文本: {}, TTS文本: {}", req.getText(), textForTTS);

            // 调用 MiniMax TTS API（使用去除角色前缀后的文本）
            byte[] audioBytes = minimaxTtsService.generateTTS(
                    textForTTS,  // 使用去除角色前缀后的文本
                    req.getVoiceId(),
                    req.getSpeed(),
                    req.getVolume(),
                    req.getPitch(),
                    req.getEmotion()
            );

            log.info("语音合成成功 - 音频大小: {} bytes", audioBytes.length);

            // 上传音频文件到文件服务
            String fileId = fileService.uploadFile(req.getVoiceId(), audioBytes, com.storycraft.common.AttachmentType.FILE_TYPE_AUDIO);
            log.info("语音文件上传成功 - fileId: {}", fileId);

            // 创建音色资源和配音资源记录（如果提供了sceneId）
            if (req.getSceneId() != null) {
                // 1. 创建或获取音色资源
                String returnedVoiceId = voiceResourceService.createOrGetVoiceResource(
                        req.getVoiceId(),  // TTS服务的音色ID
                        req.getRoleName(), // 音色名称（角色名称）
                        null,              // 音色描述
                        "CUSTOM",          // 音色来源：自定义音色（音色设计生成的）
                        null,              // 父音色ID
                        null,              // 试听音频ID
                        req.getVoiceId(),  // 用户ID
                        null               // 系列ID
                );

                // 2. 创建配音资源记录
                dubbingResourceService.createDubbingResource(
                        req.getSceneId(),  // 场景ID
                        null,              // 字幕ID（可选）
                        returnedVoiceId,   // 音色ID
                        fileId,            // 文件ID
                        req.getRoleName(), // 角色名称
                        req.getText(),     // 台词文本
                        audioBytes,        // 音频字节数组（用于解析时长）
                        req.getSpeed(),    // 语速
                        req.getPitch(),    // 音调
                        req.getVolume(),   // 音量
                        req.getEmotion()   // 情绪
                );
            }

            return fileId;

        } catch (Exception e) {
            log.error("语音合成失败 - text: {}, voiceId: {}", req.getText(), req.getVoiceId(), e);
            throw new RuntimeException("语音合成失败: " + e.getMessage(), e);
        }
    }

    @Override
    public BatchBindVoiceResp batchBindVoice(BatchBindVoiceReq req) {
        log.info("开始批量绑定音色 - bindingCount: {}", req.getBindings().size());

        try {
            // 参数校验
            if (req.getBindings() == null || req.getBindings().isEmpty()) {
                throw new IllegalArgumentException("绑定列表不能为空");
            }

            // 生成任务ID
            String taskId = "dubbing_" + System.currentTimeMillis();

            // 异步执行批量配音生成
            asyncDubbingGenerationService.batchGenerateDubbingAsync(taskId, req);

            // 构建响应
            BatchBindVoiceResp resp = new BatchBindVoiceResp();
            resp.setTaskId(taskId);
            resp.setSubtitleCount(req.getBindings().size());
            resp.setMessage("批量配音生成任务已提交，正在后台处理");

            log.info("批量绑定音色任务已提交 - taskId: {}, count: {}", taskId, req.getBindings().size());
            return resp;

        } catch (Exception e) {
            log.error("批量绑定音色失败", e);
            throw new RuntimeException("批量绑定音色失败: " + e.getMessage(), e);
        }
    }

    /**
     * 将十六进制字符串转换为字节数组
     */
    private byte[] hexStringToByteArray(String hex) {
        if (hex == null || hex.isEmpty()) {
            return new byte[0];
        }
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    /**
     * 将字符串列表转换为JSON数组字符串
     */
    private String toJsonArray(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "[]";
        }
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                json.append(",");
            }
            json.append("\"").append(values.get(i)).append("\"");
        }
        json.append("]");
        return json.toString();
    }
}
