package com.storycraft.web.dto.ai;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 图生图请求
 *
 * @author szzj
 * @date 2025/10/08
 */
@Data
public class Image2ImageReq {
    /**
     * 大模型
     */
    private String llmName;

    /**
     * 场景ID
     */
    @NotNull(message = "场景ID不能为空")
    private Long sceneId;

    /**
     * 源图片文件ID列表(最多10张)
     */
    @NotEmpty(message = "源图片文件ID列表不能为空")
    private List<String> sourceFileIds;

    /**
     * 用户提示词
     */
    @NotBlank(message = "用户提示词不能为空")
    private String userInput;

    /**
     * 图片尺寸 (例如: 1024x1024, 512x512, 1920x1080)
     * 默认: 1024x1024
     */
    private String imageSize;

    /**
     * 生成图片数量
     * 默认为4张，范围1-10
     */
    @Min(value = 1, message = "图片数量最少为1张")
    @Max(value = 10, message = "图片数量最多为10张")
    private Integer imageCount = 4;

}
