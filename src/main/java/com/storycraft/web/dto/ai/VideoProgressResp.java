package com.storycraft.web.dto.ai;

import lombok.Data;

/**
 * 视频生成进度查询响应
 *
 * @author szzj
 * @date 2025/10/04
 */
@Data
public class VideoProgressResp {

    /**
     * 文件ID
     */
    private Long fileId;

    /**
     * 生成状态: PENDING-待处理, PROCESSING-处理中, COMPLETED-已完成, FAILED-失败
     */
    private String status;

    /**
     * 附件路径（S3 对象键，完成时返回）
     */
    private String attachmentPath;

    /**
     * 播放地址（视频下载/播放URL，完成时返回）
     */
    private String playUrl;

    /**
     * 错误信息（失败时返回）
     */
    private String errorMessage;
}
