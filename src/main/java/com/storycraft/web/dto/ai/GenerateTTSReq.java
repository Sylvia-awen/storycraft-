package com.storycraft.web.dto.ai;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

/**
 * 语音合成请求参数
 *
 * @author szzj
 * @date 2025/10/09
 */
@Data
public class GenerateTTSReq {

    /**
     * 场景ID
     */
    @NotNull(message = "场景ID不能为空")
    private Long sceneId;

    /**
     * 角色名称（如：楚青、男一）
     */
    private String roleName;

    /**
     * 要合成的文本（必填）
     * 长度限制小于10000字符
     */
    @NotBlank(message = "合成文本不能为空")
    private String text;

    /**
     * 音色ID（必填）
     * 可以是系统音色、复刻音色或通过音色设计生成的voice_id
     */
    @NotBlank(message = "音色ID不能为空")
    private String voiceId;

    /**
     * 语速（可选）
     * 范围 [0.5, 2.0]，默认 1.0
     */
    private Double speed = 1.0;

    /**
     * 音量（可选）
     * 范围 (0, 10]，默认 1.0
     */
    private Double volume = 1.0;

    /**
     * 音调（可选）
     * 范围 [-12, 12]，默认 0
     */
    private int pitch = 0;

    /**
     * 情绪（可选）
     * 可选值: happy, sad, angry, fearful, disgusted, surprised, calm
     * 默认 calm（平静）
     */
    private String emotion = "calm";
}
