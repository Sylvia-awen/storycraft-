package com.storycraft.web.dto.storyboard;

import javax.validation.constraints.NotNull;
import lombok.Data;

/**
 * 更新分镜请求
 *
 * @author szzj
 * @date 2025/10/08
 */
@Data
public class UpdateStoryboardReq {
    /**
     * 分镜ID
     */
    @NotNull(message = "分镜ID不能为空")
    private Long id;

    /**
     * 顺序
     */
    private Integer storyboardOrder;

    /**
     * 开始时间(时间轴,毫秒)
     */
    private Long startTime;

    /**
     * 结束时间(时间轴,毫秒)
     */
    private Long endTime;
}
