package com.storycraft.web.dto.voice;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 更新音色请求
 *
 * @author szzj
 * @date 2025/01/27
 */
@Data
public class UpdateVoiceReq {

    /**
     * 音色ID
     */
    @NotBlank(message = "音色ID不能为空")
    private String voiceId;

    /**
     * 音色名称（如：楚青、男一）
     */
    private String voiceName;

    /**
     * 音色描述
     */
    private String voiceDescription;

    /**
     * 状态: 1-设置, 2-未设置
     */
    private Integer status;
}
