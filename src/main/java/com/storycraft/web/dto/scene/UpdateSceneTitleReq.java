package com.storycraft.web.dto.scene;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改场景标题请求
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
public class UpdateSceneTitleReq {

    /**
     * 场景ID（必填）
     */
    @NotNull(message = "场景ID不能为空")
    private Long id;

    /**
     * 场景标题
     */
    @NotBlank(message = "场景标题不能为空")
    private String sceneTitle;
}
