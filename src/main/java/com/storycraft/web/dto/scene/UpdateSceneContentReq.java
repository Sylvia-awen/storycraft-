package com.storycraft.web.dto.scene;

import javax.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 修改场景内容请求
 * 只允许修改：content、startTime、endTime
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSceneContentReq {

    /**
     * 场景内容ID（必填）
     */
    @NotNull(message = "场景内容ID不能为空")
    private Long id;

    /**
     * 内容文本
     */
    private String content;

    /**
     * 排序字段（数字越小越靠前）
     */
    private Integer orderNum;

    /**
     * 时间轴开始时间（毫秒）
     */
    private Long startTime;

    /**
     * 时间轴结束时间（毫秒）
     */
    private Long endTime;
}
