package com.storycraft.dto;

import com.storycraft.domain.SceneDO;
import com.storycraft.domain.SubtitleContentDO;
import lombok.Data;

import java.util.List;

/**
 * 场景及其字幕聚合 DTO。
 */
@Data
public class SceneWithSubtitlesDTO {
    /**
     * 场景基本信息
     */
    private SceneDO scene;

    /**
     * 场景对应的字幕列表
     */
    private List<SubtitleContentDO> subtitles;
}

