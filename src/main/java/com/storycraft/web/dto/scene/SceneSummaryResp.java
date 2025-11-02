package com.storycraft.web.dto.scene;

import lombok.Data;

/**
 * 场景摘要响应
 *
 * @author szzj
 * @date 2025/10/02
 */
@Data
public class SceneSummaryResp {

    /**
     * 场景ID
     */
    private Long sceneId;

    /**
     * 场景名称
     */
    private String sceneName;

    /**
     * 所属剧集ID
     */
    private Long episodeId;
}
