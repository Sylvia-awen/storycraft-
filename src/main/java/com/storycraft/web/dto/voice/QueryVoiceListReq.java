package com.storycraft.web.dto.voice;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 查询音色列表请求
 *
 * @author szzj
 * @date 2025/01/27
 */
@Data
public class QueryVoiceListReq {

    /**
     * seriesId
     */
    @NotBlank(message = "seriesId不能为空")
    private String seriesId;

    /**
     * 状态筛选: 1-设置, 2-未设置, null-全部
     */
    private Integer status;
}
