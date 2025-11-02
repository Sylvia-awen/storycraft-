package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.storycraft.common.DialogueTextUtils;
import com.storycraft.domain.SceneDO;
import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.domain.VoiceResourceDO;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.mapper.SubtitleContentMapper;
import com.storycraft.mapper.VoiceResourceMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.remote.minimax.service.MinimaxTtsService;
import com.storycraft.service.AsyncDubbingGenerationService;
import com.storycraft.service.DubbingResourceService;
import com.storycraft.service.LlmCallRecordService;
import com.storycraft.web.dto.ai.BatchBindVoiceReq;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 异步配音生成服务实现类
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncDubbingGenerationServiceImpl implements AsyncDubbingGenerationService {

    private final SubtitleContentMapper subtitleContentMapper;
    private final VoiceResourceMapper voiceResourceMapper;
    private final MinimaxTtsService minimaxTtsService;
    private final FileService fileService;
    private final DubbingResourceService dubbingResourceService;
    private final LlmCallRecordService llmCallRecordService;
    private final SceneRepository sceneRepository;

    @Value("${minimax.tts.model:speech-2.5-hd-preview}")
    private String ttsModel;

    @Async
    @Override
    public void batchGenerateDubbingAsync(String taskId, BatchBindVoiceReq req) {
        log.info("开始异步批量生成配音 - taskId: {}, bindingCount: {}",
                taskId, req.getBindings().size());

        try {
            int successCount = 0;
            int failCount = 0;

            // 遍历绑定列表，逐个生成配音
            for (var binding : req.getBindings()) {
                long startTime = System.currentTimeMillis();
                String userId = null;
                Long sceneId = null;
                String textForTTS = null;

                try {
                    String voiceId = binding.getVoiceId();
                    Long subtitleId = binding.getSubtitleId();

                    // 1. 查询音色资源
                    LambdaQueryWrapper<VoiceResourceDO> voiceWrapper = new LambdaQueryWrapper<>();
                    voiceWrapper.eq(VoiceResourceDO::getVoiceId, voiceId);
                    VoiceResourceDO voiceResource = voiceResourceMapper.selectOne(voiceWrapper);
                    if (voiceResource == null) {
                        log.warn("音色资源不存在 - voiceId: {}", voiceId);
                        failCount++;
                        continue;
                    }

                    // 2. 查询台词内容
                    SubtitleContentDO subtitle = subtitleContentMapper.selectById(subtitleId);
                    if (subtitle == null) {
                        log.warn("台词不存在 - subtitleId: {}", subtitleId);
                        failCount++;
                        continue;
                    }

                    // 获取场景ID和userId（用于记录LLM调用）
                    sceneId = subtitle.getSceneId();
                    if (sceneId != null) {
                        SceneDO scene = sceneRepository.getById(sceneId);
                        if (scene != null) {
                            userId = scene.getUserId();
                        }
                    }

                    String textContent = subtitle.getContent();
                    if (textContent == null || textContent.isEmpty()) {
                        log.warn("台词内容为空 - subtitleId: {}", subtitleId);
                        failCount++;
                        continue;
                    }

                    // 去除角色名称前缀（例如："陆明远：这是台词" -> "这是台词"）
                    textForTTS = DialogueTextUtils.removeRolePrefix(textContent);
                    if (textForTTS.isEmpty()) {
                        log.warn("去除角色前缀后台词内容为空 - subtitleId: {}, 原文本: {}", subtitleId, textContent);
                        failCount++;
                        continue;
                    }

                    log.info("生成配音 - subtitleId: {}, voiceId: {}, 原文本: {}, TTS文本: {}",
                            subtitleId, voiceId, textContent, textForTTS);

                    // 3. 调用TTS服务生成音频
                    byte[] audioBytes = minimaxTtsService.generateTTS(
                            textForTTS,  // 使用去除角色前缀后的文本
                            voiceId,
                            req.getSpeed(),
                            req.getVolume(),
                            req.getPitch(),
                            req.getEmotion()
                    );

                    // 4. 上传音频文件
                    String fileId = fileService.uploadFile(voiceId, audioBytes, com.storycraft.common.AttachmentType.FILE_TYPE_AUDIO);
                    log.info("配音音频上传成功 - subtitleId: {}, fileId: {}", subtitleId, fileId);

                    // 5. 创建配音资源记录（使用台词的时间轴）
                    Long dubbingResourceId = dubbingResourceService.createDubbingResourceWithTimeline(
                            subtitle.getSceneId(),        // 场景ID
                            subtitleId,                   // 字幕ID
                            voiceId,                      // 音色ID
                            fileId,                       // 文件ID
                            voiceResource.getVoiceName(), // 角色名称
                            textContent,                  // 台词文本
                            audioBytes,                   // 音频字节数组（用于解析时长）
                            req.getSpeed(),               // 语速
                            req.getPitch(),               // 音调
                            req.getVolume(),              // 音量
                            req.getEmotion(),             // 情绪
                            subtitle.getStartTime(),      // 开始时间（从台词获取）
                            subtitle.getEndTime()         // 结束时间（从台词获取）
                    );

                    // 6. 更新台词记录，绑定配音资源ID和音色ID
                    LambdaUpdateWrapper<SubtitleContentDO> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.eq(SubtitleContentDO::getId, subtitleId)
                            .set(SubtitleContentDO::getDubbingResourceId, dubbingResourceId)
                            .set(SubtitleContentDO::getVoiceId, voiceId);
                    subtitleContentMapper.update(null, updateWrapper);

                    log.info("台词绑定配音成功 - subtitleId: {}, dubbingResourceId: {}",
                            subtitleId, dubbingResourceId);
                    successCount++;

                    // 7. 记录LLM调用成功
                    if (userId != null) {
                        long durationMs = System.currentTimeMillis() - startTime;
                        try {
                            llmCallRecordService.recordSuccess(
                                    userId,
                                    null,  // seriesId
                                    null,  // episodeId
                                    sceneId,
                                    null,  // storyboardId
                                    ttsModel,  // modelName
                                    textForTTS,  // requestContent (TTS文本)
                                    "配音生成成功",  // responseContent
                                    fileId,  // responseFileId
                                    durationMs,
                                    null,  // inputTokens
                                    null,  // outputTokens
                                    null,  // totalCost
                                    "DUBBING_GENERATION"  // callSource
                            );
                        } catch (Exception recordError) {
                            log.error("记录配音生成成功日志失败 - subtitleId: {}", subtitleId, recordError);
                        }
                    }

                } catch (Exception e) {
                    log.error("生成配音失败 - binding: {}", binding, e);
                    failCount++;

                    // 记录LLM调用失败
                    if (userId != null && sceneId != null && textForTTS != null) {
                        long durationMs = System.currentTimeMillis() - startTime;
                        try {
                            llmCallRecordService.recordFailure(
                                    userId,
                                    null,  // seriesId
                                    null,  // episodeId
                                    sceneId,
                                    null,  // storyboardId
                                    ttsModel,  // modelName
                                    textForTTS,  // requestContent
                                    e.getMessage(),  // errorMessage
                                    durationMs,
                                    "DUBBING_GENERATION"  // callSource
                            );
                        } catch (Exception recordError) {
                            log.error("记录配音生成失败日志失败 - binding: {}", binding, recordError);
                        }
                    }
                }
            }

            log.info("批量配音生成完成 - taskId: {}, 成功: {}, 失败: {}", taskId, successCount, failCount);

        } catch (Exception e) {
            log.error("批量配音生成任务失败 - taskId: {}", taskId, e);
        }
    }
}
