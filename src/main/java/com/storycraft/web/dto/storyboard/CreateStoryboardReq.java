package com.storycraft.web.dto.storyboard;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建分镜请求
 *
 * @author szzj
 * @date 2025/10/08
 */
@Data
public class CreateStoryboardReq {
    /**
     * 关联场景ID
     */
    @NotNull(message = "场景ID不能为空")
    private Long sceneId;

    /**
     * 顺序
     */
    @NotNull(message = "分镜顺序不能为空")
    private Integer storyboardOrder;

    /**
     * 文件ID
     */
    @NotBlank(message = "文件ID不能为空")
    private String fileId;

    /**
     * 用户提示词
     */
    @NotBlank(message = "用户提示词不能为空")
    private String userPrompt;

}
