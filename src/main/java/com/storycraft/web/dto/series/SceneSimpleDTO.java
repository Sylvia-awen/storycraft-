package com.storycraft.web.dto.series;

import com.storycraft.domain.SubtitleContentDO;
import lombok.Data;

import java.util.List;

/**
 * 场景简要信息DTO
 * 用于剧本详情接口返回场景列表
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
public class SceneSimpleDTO {

    /**
     * 场景ID
     */
    private Long sceneId;

    /**
     * 场景名称
     */
    private String sceneName;

    /**
     * 视频预览文件ID
     */
    private String videoPreviewFileId;

    /**
     * 视频预览地址
     */
    private String videoPreviewUrl;

    /**
     * 图片尺寸 (例如: 1024x1024, 512x512, 1920x1080)
     */
    private String imageSize;

    /**
     * 图片比例 (例如: 16:9, 1:1, 4:3)
     */
    private String aspectRatio;

    /**
     * 场景的字幕/台词列表
     */
    private List<SubtitleContentDO> subtitles;
}
