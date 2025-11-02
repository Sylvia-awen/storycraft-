package com.storycraft.web.dto.storyboard;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 重新生成分镜请求
 *
 * @author szzj
 * @date 2025/10/19
 */
@Data
public class RegenerateStoryboardReq {
    /**
     * 分镜ID
     */
    @NotNull(message = "分镜ID不能为空")
    private Long storyboardId;
}