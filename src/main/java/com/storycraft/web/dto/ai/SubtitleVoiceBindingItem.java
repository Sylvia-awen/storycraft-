package com.storycraft.web.dto.ai;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

/**
 * 台词音色绑定项
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
public class SubtitleVoiceBindingItem {

    /**
     * 音色ID（voice_resource表的voice_id字段）
     */
    @NotBlank(message = "音色ID不能为空")
    private String voiceId;

    /**
     * 台词ID（subtitle_content的ID）
     */
    @NotNull(message = "台词ID不能为空")
    private Long subtitleId;
}
