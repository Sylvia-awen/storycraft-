package com.storycraft.web.dto.chat;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 查询对话历史请求参数
 *
 * @author szzj
 * @date 2025/10/12
 */
@Data
public class QueryChatHistoryReq {

    /**
     * 用户ID（必填）
     */
    @NotBlank(message = "场景ID不能为空")
    private String sceneId;


    /**
     * 聊天场景（可选）
     * SCRIPT-生成剧本, IMAGE-生成图片, AUDIO-生成音频, VIDEO-生成视频, BGM-生成背景音乐
     */
    private String chatScene;

    /**
     * 消息类型（可选）
     * USER_QUESTION-用户问题, AI_ANSWER-AI回答
     */
    private String type;

    /**
     * 页码（默认1）
     */
    private Integer pageNum = 1;

    /**
     * 每页大小（默认20，最大100）
     */
    private Integer pageSize = 20;
}
