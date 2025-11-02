package com.storycraft.web.dto.ai;

import lombok.Data;

/**
 * 视频生成响应
 *
 * @author szzj
 * @date 2025/10/04
 */
@Data
public class GenerateVideoResp {

    /**
     * 文件ID，用于查询生成进度
     */
    private Long fileId;

    /**
     * 生成状态
     */
    private String status;

    /**
     * 提示信息
     */
    private String message;
}
