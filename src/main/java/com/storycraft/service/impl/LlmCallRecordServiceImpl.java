package com.storycraft.service.impl;

import com.storycraft.domain.LlmCallRecordDO;
import com.storycraft.mapper.LlmCallRecordMapper;
import com.storycraft.service.LlmCallRecordService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * LLM调用记录Service实现
 *
 * @author szzj
 * @date 2025/10/18
 */
@Slf4j
@Service
@AllArgsConstructor
public class LlmCallRecordServiceImpl implements LlmCallRecordService {

    private final LlmCallRecordMapper llmCallRecordMapper;

    @Override
    public Long recordSuccess(String userId, Long seriesId, Long episodeId, Long sceneId, Long storyboardId,
                             String modelName, String requestContent, String responseContent,
                             String responseFileId, Long durationMs, Long inputTokens, Long outputTokens,
                             BigDecimal totalCost, String callSource) {
        LlmCallRecordDO record = new LlmCallRecordDO();
        record.setUserId(userId);
        record.setSeriesId(seriesId);
        record.setEpisodeId(episodeId);
        record.setSceneId(sceneId);
        record.setStoryboardId(storyboardId);
        record.setModelName(modelName);
        record.setRequestContent(requestContent);
        record.setResponseContent(responseContent);
        record.setResponseFileId(responseFileId);
        record.setStatus(1);  // 1-成功
        record.setErrorMessage(null);
        record.setDurationMs(durationMs);
        record.setInputTokens(inputTokens);
        record.setOutputTokens(outputTokens);
        record.setTotalCost(totalCost);
        record.setCallSource(callSource);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());

        llmCallRecordMapper.insert(record);
        log.info("LLM调用成功已记录 - modelName: {}, userId: {}, duration: {}ms, inputTokens: {}, outputTokens: {}",
                modelName, userId, durationMs, inputTokens, outputTokens);

        return record.getId();
    }

    @Override
    public Long recordFailure(String userId, Long seriesId, Long episodeId, Long sceneId, Long storyboardId,
                             String modelName, String requestContent, String errorMessage,
                             Long durationMs, String callSource) {
        LlmCallRecordDO record = new LlmCallRecordDO();
        record.setUserId(userId);
        record.setSeriesId(seriesId);
        record.setEpisodeId(episodeId);
        record.setSceneId(sceneId);
        record.setStoryboardId(storyboardId);
        record.setModelName(modelName);
        record.setRequestContent(requestContent);
        record.setResponseContent(null);
        record.setResponseFileId(null);
        record.setStatus(2);  // 2-失败
        record.setErrorMessage(errorMessage);
        record.setDurationMs(durationMs);
        record.setInputTokens(null);
        record.setOutputTokens(null);
        record.setTotalCost(null);
        record.setCallSource(callSource);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());

        llmCallRecordMapper.insert(record);
        log.warn("LLM调用失败已记录 - modelName: {}, userId: {}, error: {}", modelName, userId, errorMessage);

        return record.getId();
    }

    @Override
    public Long recordTimeout(String userId, Long seriesId, Long episodeId, Long sceneId, Long storyboardId,
                             String modelName, String requestContent, Long durationMs, String callSource) {
        LlmCallRecordDO record = new LlmCallRecordDO();
        record.setUserId(userId);
        record.setSeriesId(seriesId);
        record.setEpisodeId(episodeId);
        record.setSceneId(sceneId);
        record.setStoryboardId(storyboardId);
        record.setModelName(modelName);
        record.setRequestContent(requestContent);
        record.setResponseContent(null);
        record.setResponseFileId(null);
        record.setStatus(3);  // 3-超时
        record.setErrorMessage("Request timeout");
        record.setDurationMs(durationMs);
        record.setInputTokens(null);
        record.setOutputTokens(null);
        record.setTotalCost(null);
        record.setCallSource(callSource);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());

        llmCallRecordMapper.insert(record);
        log.warn("LLM调用超时已记录 - modelName: {}, userId: {}, duration: {}ms", modelName, userId, durationMs);

        return record.getId();
    }

    @Override
    public Long saveRecord(LlmCallRecordDO record) {
        if (record.getCreateTime() == null) {
            record.setCreateTime(LocalDateTime.now());
        }
        if (record.getUpdateTime() == null) {
            record.setUpdateTime(LocalDateTime.now());
        }

        llmCallRecordMapper.insert(record);
        log.info("LLM调用记录已保存 - id: {}", record.getId());

        return record.getId();
    }
}
