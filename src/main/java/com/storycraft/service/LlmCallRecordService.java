package com.storycraft.service;

import com.storycraft.domain.LlmCallRecordDO;

import java.math.BigDecimal;

/**
 * LLM调用记录Service接口
 *
 * @author szzj
 * @date 2025/10/18
 */
public interface LlmCallRecordService {

    /**
     * 记录LLM调用成功
     *
     * @param userId 用户ID
     * @param seriesId 系列ID
     * @param episodeId 剧集ID
     * @param sceneId 场景ID
     * @param storyboardId 分镜ID
     * @param modelName 模型名称
     * @param requestContent 请求内容
     * @param responseContent 响应内容
     * @param responseFileId 响应文件ID（可选）
     * @param durationMs 调用耗时（毫秒）
     * @param inputTokens 输入Token数
     * @param outputTokens 输出Token数
     * @param totalCost 调用成本
     * @param callSource 调用来源
     * @return 记录ID
     */
    Long recordSuccess(String userId, Long seriesId, Long episodeId, Long sceneId, Long storyboardId,
                      String modelName, String requestContent, String responseContent,
                      String responseFileId, Long durationMs, Long inputTokens, Long outputTokens,
                      BigDecimal totalCost, String callSource);

    /**
     * 记录LLM调用失败
     *
     * @param userId 用户ID
     * @param seriesId 系列ID
     * @param episodeId 剧集ID
     * @param sceneId 场景ID
     * @param storyboardId 分镜ID
     * @param modelName 模型名称
     * @param requestContent 请求内容
     * @param errorMessage 错误信息
     * @param durationMs 调用耗时（毫秒）
     * @param callSource 调用来源
     * @return 记录ID
     */
    Long recordFailure(String userId, Long seriesId, Long episodeId, Long sceneId, Long storyboardId,
                      String modelName, String requestContent, String errorMessage,
                      Long durationMs, String callSource);

    /**
     * 记录LLM调用超时
     *
     * @param userId 用户ID
     * @param seriesId 系列ID
     * @param episodeId 剧集ID
     * @param sceneId 场景ID
     * @param storyboardId 分镜ID
     * @param modelName 模型名称
     * @param requestContent 请求内容
     * @param durationMs 调用耗时（毫秒）
     * @param callSource 调用来源
     * @return 记录ID
     */
    Long recordTimeout(String userId, Long seriesId, Long episodeId, Long sceneId, Long storyboardId,
                      String modelName, String requestContent, Long durationMs, String callSource);

    /**
     * 保存LLM调用记录
     *
     * @param record 调用记录
     * @return 记录ID
     */
    Long saveRecord(LlmCallRecordDO record);
}
