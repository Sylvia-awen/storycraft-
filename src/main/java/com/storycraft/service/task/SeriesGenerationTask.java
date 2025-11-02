package com.storycraft.service.task;

import com.storycraft.common.GenerationStatus;
import com.storycraft.domain.ChatHistoryDO;
import com.storycraft.domain.SeriesDO;
import com.storycraft.infrastructure.repository.ChatHistoryRepository;
import com.storycraft.infrastructure.repository.SeriesRepository;
import com.storycraft.llm.util.EpisodeGenerator;
import com.storycraft.remote.aws.prompt.service.CallPromptTemplateService;
import com.storycraft.service.ScriptParseService;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncReq;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 系列生成异步任务
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeriesGenerationTask {

    private final SeriesRepository seriesRepository;
    private final EpisodeGenerator episodeGenerator;
    private final CallPromptTemplateService callPromptTemplateService;
    private final ScriptParseService scriptParseService;
    private final ChatHistoryRepository chatHistoryRepository;

    /**
     * 异步执行剧本生成
     */
    @Async
    public void generateSeriesAsync(Long seriesId, CreateEpisodeAsyncReq req, String promptManagerToken) {
        long startTime = System.currentTimeMillis();
        try {
            log.info("开始异步生成剧本 - seriesId: {}", seriesId);

            // 1. 更新状态为PROCESSING
            updateSeriesStatus(seriesId, GenerationStatus.PROCESSING.getCode(), null, null);

            // 2. 记录用户问题到对话历史
            saveChatHistory(req.getUserId(), "USER_QUESTION", "TEXT", "SCRIPT", req.getUserInput());

            // 3. 调用接口获取提示词
            String promptTemplate = callPromptTemplateService.getPromptTemplate(promptManagerToken);
            String prompt = req.getUserInput() + "\n" + promptTemplate;

            // 4. 调用EpisodeGenerator生成剧本
            long llmStartTime = System.currentTimeMillis();
            String generatedContent = episodeGenerator.generateSync(prompt, req.getProvider());
            long llmEndTime = System.currentTimeMillis();
            log.info("LLM生成剧本耗时: {} ms ({} s),\n剧本内容{}", llmEndTime - llmStartTime,
                    String.format("%.2f", (llmEndTime - llmStartTime) / 1000.0),generatedContent);

            // 5. 记录AI回答到对话历史
            saveChatHistory(req.getUserId(), "AI_ANSWER", "TEXT", "SCRIPT", generatedContent);

            // 6. 先保存生成内容(状态仍为PROCESSING)
            updateSeriesContentOnly(seriesId, generatedContent);

            // 7. 解析并保存剧本到数据库
            if (generatedContent != null && !generatedContent.trim().isEmpty()) {
                try {
                    long parseStartTime = System.currentTimeMillis();
                    scriptParseService.parseAndSave(seriesId, generatedContent);
                    long parseEndTime = System.currentTimeMillis();
                    log.info("剧本解析并入库成功 - seriesId: {}, 解析耗时: {} ms",
                            seriesId, parseEndTime - parseStartTime);
                } catch (Exception parseException) {
                    log.error("剧本解析失败 - seriesId: {}", seriesId, parseException);
                    // 解析失败则设置为FAILED状态
                    updateSeriesStatus(seriesId, GenerationStatus.FAILED.getCode(), null,
                            "剧本解析失败: " + parseException.getMessage());
                    return;
                }
            }

            // 8. 所有数据入库成功后,才更新状态为COMPLETED
            updateSeriesStatus(seriesId, GenerationStatus.COMPLETED.getCode(), null, null);

            long endTime = System.currentTimeMillis();
            long totalDuration = endTime - startTime;
            log.info("剧本生成任务完成 - seriesId: {}, 总耗时: {} ms ({} s)",
                    seriesId, totalDuration, String.format("%.2f", totalDuration / 1000.0));

        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long totalDuration = endTime - startTime;
            log.error("剧本生成失败 - seriesId: {}, 耗时: {} ms", seriesId, totalDuration, e);
            updateSeriesStatus(seriesId, GenerationStatus.FAILED.getCode(), null, e.getMessage());
        }
    }

    /**
     * 更新系列生成状态
     */
    private void updateSeriesStatus(Long seriesId, String generationStatus, String generatedContent, String errorMessage) {
        SeriesDO series = seriesRepository.getById(seriesId);
        if (series == null) {
            log.error("系列不存在，无法更新状态 - seriesId: {}", seriesId);
            return;
        }

        series.setGenerationStatus(generationStatus);
        if (generatedContent != null) {
            series.setContent(generatedContent);
        }
        series.setErrorMessage(errorMessage);
        series.setUpdateTime(LocalDateTime.now());
        seriesRepository.save(series);
    }

    /**
     * 仅更新系列生成内容，不改变状态
     */
    private void updateSeriesContentOnly(Long seriesId, String generatedContent) {
        SeriesDO series = seriesRepository.getById(seriesId);
        if (series == null) {
            log.error("系列不存在，无法更新内容 - seriesId: {}", seriesId);
            return;
        }

        series.setContent(generatedContent);
        series.setUpdateTime(LocalDateTime.now());
        seriesRepository.save(series);
        log.info("剧本内容已保存 - seriesId: {}, 状态保持为: {}", seriesId, series.getGenerationStatus());
    }

    /**
     * 保存对话历史记录
     */
    private void saveChatHistory(String userId, String type, String messageType, String chatScene, String content) {
        try {
            ChatHistoryDO chatHistory = new ChatHistoryDO();
            chatHistory.setUserId(userId);
            chatHistory.setType(type);
            chatHistory.setMessageType(messageType);
            chatHistory.setChatScene(chatScene);
            chatHistory.setContent(content);
            chatHistory.setSendTime(LocalDateTime.now());
            chatHistory.setCreateTime(LocalDateTime.now());
            chatHistory.setUpdateTime(LocalDateTime.now());

            chatHistoryRepository.save(chatHistory);
            log.info("保存对话历史成功 - userId: {}, type: {}, scene: {}", userId, type, chatScene);
        } catch (Exception e) {
            log.error("保存对话历史失败 - userId: {}, type: {}", userId, type, e);
            // 对话历史保存失败不影响主流程，只记录日志
        }
    }
}

