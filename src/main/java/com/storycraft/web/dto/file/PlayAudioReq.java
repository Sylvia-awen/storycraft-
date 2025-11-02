package com.storycraft.web.dto.file;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 播放音频请求参数
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
public class PlayAudioReq {

    /**
     * 场景内容ID
     */
    @NotNull(message = "场景内容ID不能为空")
    private Long sceneContentId;
}
