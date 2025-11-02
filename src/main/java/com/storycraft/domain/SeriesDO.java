package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系列 DO
 *
 * @author szzj
 * @date 2025/01/02
 */
@Data
@TableName("series")
public class SeriesDO {

    /**
     * 系列ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private String userId;

    /**
     * 系列名称
     */
    @TableField("series_name")
    private String seriesName;

    /**
     * 系列描述
     */
    @TableField("series_description")
    private String seriesDescription;

    /**
     * 用户输入
     */
    @TableField("user_input")
    private String userInput;

    /**
     * 提示词
     */
    @TableField("prompt")
    private String prompt;

    /**
     * 生成状态: PENDING-待处理, PROCESSING-处理中, COMPLETED-已完成, FAILED-失败
     */
    @TableField("generation_status")
    private String generationStatus;

    /**
     * 错误信息，失败时记录错误详情
     */
    @TableField("error_message")
    private String errorMessage;

    /**
     * AI生成剧本的原始返回内容
     */
    @TableField("content")
    private String content;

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
