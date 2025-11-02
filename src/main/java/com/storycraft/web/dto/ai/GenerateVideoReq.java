package com.storycraft.web.dto.ai;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class GenerateVideoReq {

    /**
     * 场景ID
     */
    @NotBlank(message = "场景ID不能为空")
    private String sceneId;

    /**
     * 大模型名称
     */
    private String llmName;

    /**
     * 用户提示词
     */
    @NotBlank(message = "用户提示词不能为空")
    private String userMessage;

    /**
     * 是否使用图片生成视频
     * true: 图生视频, false: 文本生成视频
     */
    private Boolean useImageGeneration;

    /**
     * 图像文件ID列表(图生视频时必填)
     */
    private List<String> images;

    /**
     * 分辨率 (480p/720p/1080p)
     * 默认: 1080p
     */
    private String resolution;

    /**
     * 宽高比 (16:9/4:3/1:1/3:4/9:16/21:9/keep_ratio/adaptive)
     * 默认: 16:9
     */
    private String ratio;

    /**
     * 持续时间(毫秒) (最长90000毫秒)
     * 默认: 5000
     */
    @Max(value = 12000, message = "视频时长不能超过12 秒")
    @Min(value = 2000, message = "视频时长不能小于2秒")
    private Integer durationMillis;
}
