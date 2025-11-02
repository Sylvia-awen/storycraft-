package com.storycraft.web.dto.episode;

import lombok.Data;

/**
 * 剧集摘要响应
 * 三层结构: Series -> Episode -> Scene
 *
 * @author szzj
 * @date 2025/01/02
 */
@Data
public class EpisodeSummaryResp {

    /**
     * 系列ID
     */
    private Long seriesId;

    /**
     * 系列名称
     */
    private String seriesName;

    /**
     * 剧集ID
     */
    private Long episodeId;

    /**
     * 剧集名称
     */
    private String episodeName;
}
