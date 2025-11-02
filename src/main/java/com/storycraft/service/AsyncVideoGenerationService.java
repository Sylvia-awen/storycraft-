package com.storycraft.service;

import com.storycraft.web.dto.ai.GenerateVideoReq;

/**
 * 异步视频生成服务接口
 *
 * @author szzj
 * @date 2025/10/09
 */
public interface AsyncVideoGenerationService {

    /**
     * 异步执行视频生成任务
     *
     * @param chatHistoryId 聊天记录ID，用于更新生成结果
     * @param req           生成请求
     */
    void generateVideoAsync(Long chatHistoryId, GenerateVideoReq req);
}
