package com.storycraft.web.dto.chat;

import lombok.Data;

/**
 * 对话历史中的附件信息
 * 统一返回文件ID、名称和下载链接
 */
@Data
public class ChatHistoryFileResp {

    /**
     * 文件ID
     */
    private String fileId;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 下载链接
     */
    private String downloadUrl;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 文件类型
     */
    private String fileType;
}
