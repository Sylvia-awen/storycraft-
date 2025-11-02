package com.storycraft.dto;

import com.storycraft.domain.EpisodeDO;
import lombok.Data;

import java.util.List;

/**
 * 剧集（含场景）DTO
 * 包含剧集基本信息和关联的场景列表
 *
 * @author szzj
 * @date 2025/01/02
 */
@Data
public class EpisodeWithScenesDTO {

    /**
     * 剧集基本信息
     */
    private EpisodeDO episode;

    /**
     * 场景列表（含字幕）
     */
    private List<SceneWithSubtitlesDTO> scenes;
}
