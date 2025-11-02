package com.storycraft.web.dto.file;

import lombok.Data;

/**
 * 上传文件响应
 *
 * @author szzj
 * @date 2025/10/08
 */
@Data
public class UploadFileResp {
    /**
     * 文件ID
     */
    private String fileId;

    /**
     * 文件下载URL
     */
    private String fileUrl;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 文件大小(字节)
     */
    private Long fileSize;
}
