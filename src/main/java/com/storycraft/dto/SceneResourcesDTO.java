package com.storycraft.dto;

import com.storycraft.domain.BgmResourceDO;
import com.storycraft.domain.DubbingResourceDO;
import com.storycraft.domain.StoryboardDO;
import com.storycraft.domain.SubtitleContentDO;
import lombok.Data;

import java.util.List;

/**
 * 场景资源聚合DTO
 * 包含一个场景下的所有相关资源
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
public class SceneResourcesDTO {

    /**
     * 场景ID
     */
    private Long sceneId;

    /**
     * 台词列表（字幕内容）
     */
    private List<SubtitleContentDO> subtitles;

    /**
     * 分镜列表
     */
    private List<StoryboardDO> storyboards;

    /**
     * 配音资源列表（角色台词音频）
     */
    private List<DubbingResourceDO> dubbings;

    /**
     * BGM资源列表（背景音乐和音效）
     */
    private List<BgmResourceDO> bgms;
}
