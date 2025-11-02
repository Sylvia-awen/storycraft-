package com.storycraft.dto;

import com.storycraft.domain.SceneDO;
import com.storycraft.domain.EpisodeDO;
import lombok.Data;

import java.util.List;

/**
 * 剧集聚合 DTO：剧集信息 + 场景列表 + 每个场景的分镜聚合。
 */
@Data
public class EpisodeAggregationDTO {
    private EpisodeDO episode;
    private List<SceneDO> scenes;
    private List<StoryboardAggregationDTO> storyboards; // 可选：也可按场景分组提供映射
}