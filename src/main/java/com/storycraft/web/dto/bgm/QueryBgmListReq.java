package com.storycraft.web.dto.bgm;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 查询音效列表请求
 *
 * @author szzj
 * @date 2025/01/27
 */
@Data
public class QueryBgmListReq {

    /**
     * 系列ID
     */
    @NotBlank(message = "系列ID不能为空")
    private String seriesId;
}
