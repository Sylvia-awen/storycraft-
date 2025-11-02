package com.storycraft.web.dto.storyboard;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建特殊分镜请求（问题类型分镜）
 *
 * @author szzj
 * @date 2025/10/19
 */
@Data
public class CreateSpecialStoryboardReq {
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
     * 试题信息（包含标题和选项）
     */
    @Valid
    @NotNull(message = "试题信息不能为空")
    private QuestionInfo questionInfo;
}
