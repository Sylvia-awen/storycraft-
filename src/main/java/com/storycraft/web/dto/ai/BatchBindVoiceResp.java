package com.storycraft.web.dto.ai;

import lombok.Data;

/**
 * 批量绑定音色响应
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
public class BatchBindVoiceResp {

    /**
     * 任务ID（用于查询生成进度）
     */
    private String taskId;

    /**
     * 提交的台词数量
     */
    private Integer subtitleCount;

    /**
     * 消息
     */
    private String message;
}
