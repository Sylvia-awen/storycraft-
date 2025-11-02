package com.storycraft.web.dto.series;

import lombok.Data;

import java.util.List;

/**
 * 剧本详情响应（简化版）
 * 只包含系列内容和场景列表
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
public class SeriesDetailSimpleResp {

    /**
     * 系列内容（AI生成的剧本原始内容）
     */
    private String seriesContent;
    /**
     * 用户输入
     */
    private String userInput;
    /**
     * 系列id
     */
    private Long seriesId;

    /**
     * 场景列表
     */
    private List<SceneSimpleDTO> scenes;

    /**
     * 生成状态: PENDING-待处理, PROCESSING-处理中, COMPLETED-已完成, FAILED-失败
     */
    private String generationStatus;

    /**
     * 生成状态描述
     */
    private String generationStatusDesc;

    /**
     * 错误信息（失败时返回）
     */
    private String errorMessage;
}
