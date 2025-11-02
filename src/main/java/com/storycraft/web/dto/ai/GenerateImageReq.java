package com.storycraft.web.dto.ai;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GenerateImageReq {

    /**
     * 大模型
     * doubao-seedream-4.0   多图
     * doubao-seededit-3.0-i2 --单图
     * doubao-seedream-4.0 图片编辑  不支持图生图
     */
    private String llmName;

    /**
     * 场景ID
     */
    @NotNull(message = "场景ID不能为空")
    private Long sceneId;

    /**
     * 用户输入
     */
    @NotBlank(message = "用户提示词不能为空")
    private String userInput;

    /**
     * 持续时长(毫秒)
     * 用于设置图片展示时长
     */
    private Integer durationMillis;

    /**
     * 生成图片数量
     * 默认为4张，范围1-10
     */
    @Min(value = 1, message = "图片数量最少为1张")
    @Max(value = 10, message = "图片数量最多为10张")
    private Integer imageCount = 4;

}
