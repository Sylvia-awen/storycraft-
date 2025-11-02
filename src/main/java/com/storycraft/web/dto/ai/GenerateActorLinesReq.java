package com.storycraft.web.dto.ai;

import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GenerateActorLinesReq {

    /**
     * 剧本剧集id
     */
    public String episodeSceneId;

    /**
     * 场景ID
     */
    @NotNull(message = "场景ID不能为空")
    private Long sceneId;

    /**
     * 大模型
     */
    private String llmName;

    /**
     * 中年人 老年人 女孩 男孩
     * */
    private String speaker;
    /**
     * 语速，例如 0.5 ~ 2.0，默认 1.0
     * */
    private Double speed;
    /**
     * 音调，例如 -10.0 ~ 10.0，单位 Hz 或相对偏移
     * */
    private int pitch;
    /**
     * 音量，例如 0.0 ~ 1.0 或 0 ~ 100
     * */
    private Double volume;
    /**
     * 情感类型，如 "happy", "sad", "angry", "neutral"
     * */
    private String emotion;
    /**
     * 语音风格，如 "news", "chat", "narration"
     * */
    private String style;
    /**
     * 全局停顿时长（毫秒），可选
     * */
    private Integer pause;
    /**
     * 用户提示词
     * */
    private String userInput;
}
