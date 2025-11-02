package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * LLM调用记录数据对象，对应 `llm_call_record` 表
 * 用于记录所有调用大模型（如DeepSeek、Gemini等）的请求和响应信息
 *
 * @author szzj
 * @date 2025/10/18
 */
@Data
@TableName("llm_call_record")
public class LlmCallRecordDO {

    /**
     * 记录ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private String userId;

    /**
     * 系列ID
     */
    @TableField("series_id")
    private Long seriesId;

    /**
     * 剧集ID
     */
    @TableField("episode_id")
    private Long episodeId;

    /**
     * 场景ID
     */
    @TableField("scene_id")
    private Long sceneId;

    /**
     * 分镜ID
     */
    @TableField("storyboard_id")
    private Long storyboardId;

    /**
     * 模型名称（如deepseek-chat, gemini-pro等）
     */
    @TableField("model_name")
    private String modelName;

    /**
     * 请求内容（超过text长度则截取）
     */
    @TableField("request_content")
    private String requestContent;

    /**
     * 响应内容（超过text长度则截取），如果是文件存储文件ID
     */
    @TableField("response_content")
    private String responseContent;

    /**
     * 响应文件ID（当返回是文件时）
     */
    @TableField("response_file_id")
    private String responseFileId;

    /**
     * 调用状态：1-成功，2-失败，3-超时
     */
    @TableField("status")
    private Integer status;

    /**
     * 错误信息（仅在失败或超时时非空）
     */
    @TableField("error_message")
    private String errorMessage;

    /**
     * 调用耗时（毫秒）
     */
    @TableField("duration_ms")
    private Long durationMs;

    /**
     * 输入Token数
     */
    @TableField("input_tokens")
    private Long inputTokens;

    /**
     * 输出Token数
     */
    @TableField("output_tokens")
    private Long outputTokens;

    /**
     * 调用成本
     */
    @TableField("total_cost")
    private BigDecimal totalCost;

    /**
     * 调用来源（如Web、API、System等）
     */
    @TableField("call_source")
    private String callSource;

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
}
