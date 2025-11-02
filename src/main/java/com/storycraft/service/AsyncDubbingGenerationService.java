package com.storycraft.service;

import com.storycraft.web.dto.ai.BatchBindVoiceReq;

/**
 * 异步配音生成服务接口
 *
 * @author szzj
 * @date 2025/10/10
 */
public interface AsyncDubbingGenerationService {

    /**
     * 异步批量生成配音
     *
     * @param taskId 任务ID
     * @param req 批量绑定音色请求
     */
    void batchGenerateDubbingAsync(String taskId, BatchBindVoiceReq req);
}
