package com.storycraft.dto;

import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.domain.StoryboardDO;
import lombok.Data;

import java.util.List;

/**
 * 场景详情 DTO
 * 包含场景基本信息、字幕列表和分镜列表
 *
 * @author szzj
 * @date 2025/01/02
 */
@Data
public class SceneDetailDTO {

    /**
     * 场景基本信息
     */
    private SceneDO scene;

    /**
     * 字幕内容列表
     */
    private List<SubtitleContentDO> contents;

    /**
     * 分镜列表
     */
    private List<StoryboardDO> storyboards;
}
