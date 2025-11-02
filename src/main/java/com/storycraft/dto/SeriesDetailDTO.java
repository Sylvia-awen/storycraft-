package com.storycraft.dto;

import com.storycraft.domain.SeriesDO;
import lombok.Data;

import java.util.List;

/**
 * 系列详情 DTO
 * 包含系列基本信息和关联的剧集列表
 *
 * @author szzj
 * @date 2025/01/02
 */
@Data
public class SeriesDetailDTO {

    /**
     * 系列基本信息
     */
    private SeriesDO series;

    /**
     * 剧集列表（含场景）
     */
    private List<EpisodeWithScenesDTO> episodes;
}
