package com.storycraft.web.dto.scene;

import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.domain.StoryboardDO;
import javax.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 更新场景请求DTO
 *
 * @author szzj
 * @date 2025/10/02
 */
@Data
public class UpdateSceneReq {
    /**
     * 场景名称
     */
    @NotBlank(message = "场景名称不能为空")
    private String sceneName;

    /**
     * 字幕内容
     */
    private List<SubtitleContentDO> sceneContents;

    /**
     * 分镜
     */
    private List<StoryboardDO> storyboards;
}
