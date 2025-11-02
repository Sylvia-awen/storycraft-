package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 对话历史记录 DO
 *
 * @author szzj
 * @date 2025/10/06
 */
@Data
@TableName("chat_history")
public class ChatHistoryDO {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private String userId;

    /**
     * 关联场景ID
     */
    @TableField("scene_id")
    private Long sceneId;

    /**
     * 消息类型: USER_QUESTION-用户问题, AI_ANSWER-AI回答
     */
    @TableField("type")
    private String type;

    /**
     * 发送时间
     */
    @TableField("send_time")
    private LocalDateTime sendTime;

    /**
     * 消息类型: TEXT-文本, FILE-文件
     */
    @TableField("message_type")
    private String messageType;

    /**
     * 聊天场景: SCRIPT-生成剧本, IMAGE-生成图片, AUDIO-生成音频, VIDEO-生成视频, BGM-生成背景音乐
     */
    @TableField("chat_scene")
    private String chatScene;

    /**
     * 消息内容
     */
    @TableField("user_prompt")
    private String userPrompt;

    /**
     * 消息内容
     */
    @TableField("content")
    private String content;

    /**
     * 文件ID列表（JSON数组），查询时再转换为下载链接
     */
    @TableField("file_list")
    private String fileList;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;

    @TableField("cover")
    private String cover;
}
