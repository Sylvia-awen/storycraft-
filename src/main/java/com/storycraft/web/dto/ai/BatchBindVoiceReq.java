package com.storycraft.web.dto.ai;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量绑定音色请求参数
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
public class BatchBindVoiceReq {

    /**
     * 台词音色绑定列表
     * 格式: [{"voiceId": xxx, "subtitleId": xxx}]
     */
    @NotEmpty(message = "台词音色绑定列表不能为空")
    @Valid
    private List<SubtitleVoiceBindingItem> bindings;

    /**
     * 语速（可选，全局配置）
     * 范围 [0.5, 2.0]，默认 1.0
     */
    private Double speed = 1.0;

    /**
     * 音量（可选，全局配置）
     * 范围 (0, 10]，默认 1.0
     */
    private Double volume = 1.0;

    /**
     * 音调（可选，全局配置）
     * 范围 [-12, 12]，默认 0
     */
    private int pitch = 0;

    /**
     * 情绪（可选，全局配置）
     * 可选值: happy, sad, angry, fearful, disgusted, surprised, calm
     * 默认 calm（平静）
     */
    private String emotion = "calm";
}
