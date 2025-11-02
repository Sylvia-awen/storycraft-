package com.storycraft.web.dto.subtitle;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建字幕请求
 *
 * @author szzj
 * @date 2025/01/27
 */
@Data
public class CreateSubtitleReq {

    /**
     * 分镜ID
     */
    @NotBlank(message = "分镜ID不能为空")
    private String storyboardId;

    /**
     * 开始时间(时间轴,毫秒)
     */
    @NotNull(message = "开始时间不能为空")
    private Long startTime;

    /**
     * 结束时间(时间轴,毫秒)
     */
    @NotNull(message = "结束时间不能为空")
    private Long endTime;

    /**
     * 字幕内容
     */
    @NotBlank(message = "字幕内容不能为空")
    private String content;
}