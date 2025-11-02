package com.storycraft.web.dto.episode;

import javax.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 异步创建系列请求DTO
 *
 * @author szzj
 * @date 2025/01/02
 */
@Data
public class CreateEpisodeAsyncReq {
    /**
     * 用户ID
     */
    @NotBlank(message = "用户ID不能为空")
    private String userId;

    /**
     * 用户输入内容
     */
    @NotBlank(message = "用户输入内容不能为空")
    private String userInput;

    /**
     * 系列名称 (可选,不提供则使用默认值)
     */
    private String seriesName;

    /**
     * 系列描述 (可选)
     */
    private String seriesDescription;

    /**
     * LLM 提供商 (可选, 不提供则使用配置的默认提供商)
     * 可选值: "deepseek", "gemini"
     */
    private String provider;
}
