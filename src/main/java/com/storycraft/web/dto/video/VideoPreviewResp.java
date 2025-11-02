package com.storycraft.web.dto.video;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视频预览响应
 *
 * @author szzj
 * @date 2025/10/12
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoPreviewResp {

    /**
     * 文件ID
     */
    private String fileId;

    /**
     * 视频下载URL
     */
    private String downloadUrl;

    /**
     * 最后一帧
     * */
    private String lastFrame;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 视频时长（毫秒）
     */
    private Long duration;
}
