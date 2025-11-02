package com.storycraft.web.dto.file;

import lombok.Builder;
import lombok.Data;

/**
 * 上传文件DTO
 *
 * @author szzj
 * @date 2025/10/09
 */
@Data
@Builder
public class UploadFileDto {

    /**
     * 用户ID（必填）
     */
    private String userId;

    /**
     * 文件字节数组（必填）
     */
    private byte[] fileBytes;

    /**
     * 文件名（必填）
     */
    private String fileName;

    /**
     * 文件类型: AUDIO/VIDEO/IMAGE（必填）
     */
    private String fileType;

    /**
     * 附件用途类型（可选）
     * BGM/ACTOR_LINE/STORYBOARD_VIDEO/STORYBOARD_IMAGE/SUBTITLE/OTHER
     */
    private String attachmentType;

    /**
     * 持续时长(毫秒，音视频可选)
     */
    private Long duration;

    /**
     * 缩略图URL（可选）
     */
    private String thumbnailUrl;
}
