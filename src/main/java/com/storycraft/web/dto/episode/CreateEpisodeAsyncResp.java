package com.storycraft.web.dto.episode;

import lombok.Data;

/**
 * 异步创建系列响应DTO
 *
 * @author liucanhui
 * @date 2025/10/02
 */
@Data
public class CreateEpisodeAsyncResp {
    /**
     * 系列ID
     */
    private Long seriesId;

    /**
     * 提示信息
     */
    private String message;
}
