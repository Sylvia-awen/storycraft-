package com.storycraft.service;

import org.springframework.http.ResponseEntity;

/**
 * 文件下载服务接口
 */
public interface FileDownloadService {

    /**
     * 预览文件（inline方式）
     *
     * @param fileId 文件ID
     * @param fileName 文件名
     * @param rangeHeader Range请求头
     * @return 文件响应
     */
    ResponseEntity<byte[]> previewFile(String fileId, String fileName, String rangeHeader);

    /**
     * 下载文件（attachment方式）
     *
     * @param fileId 文件ID
     * @param fileName 文件名
     * @return 文件响应
     */
    ResponseEntity<byte[]> downloadFile(String fileId, String fileName);
}
