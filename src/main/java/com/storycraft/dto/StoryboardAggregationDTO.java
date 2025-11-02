package com.storycraft.dto;

import com.storycraft.domain.StoryboardDO;
import com.storycraft.domain.SubtitleContentDO;
import lombok.Data;

import java.util.List;

/**
 * 分镜聚合 DTO：包含分镜本体、字幕与附件列表。
 */
@Data
public class StoryboardAggregationDTO {
    private StoryboardDO storyboard;
    private List<SubtitleContentDO> subtitles;
}