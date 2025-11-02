package com.storycraft.web.dto.ai;

import javax.validation.constraints.NotNull;
import lombok.Data;

/**
 * 视频生成进度查询请求
 *
 * @author szzj
 * @date 2025/10/04
 */
@Data
public class VideoProgressReq {

    /**
     * 文件ID
     */
    @NotNull(message = "文件ID不能为空")
    private Long fileId;
}
