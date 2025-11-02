package com.storycraft.web.dto.chat;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 对话历史响应
 *
 * @author szzj
 * @date 2025/10/12
 */
@Data
public class ChatHistoryResp {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 消息类型: USER_QUESTION-用户问题, AI_ANSWER-AI回答
     */
    private String type;

    /**
     * 消息类型描述
     */
    private String typeDesc;

    /**
     * 发送时间
     */
    private LocalDateTime sendTime;

    /**
     * 消息格式: TEXT-文本, FILE-文件
     */
    private String messageType;

    /**
     * 聊天场景: SCRIPT-生成剧本, IMAGE-生成图片, AUDIO-生成音频, VIDEO-生成视频, BGM-生成背景音乐
     */
    private String chatScene;

    /**
     * 聊天场景描述
     */
    private String chatSceneDesc;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 用户提示词（仅当 type=AI_ANSWER 时记录用户输入）
     */
    private String userPrompt;

    /**
     * 关联文件列表
     */
    private List<ChatHistoryFileResp> files;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    /**
     * 封面
     */
    private String cover;
}
