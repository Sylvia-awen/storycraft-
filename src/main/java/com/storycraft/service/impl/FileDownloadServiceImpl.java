package com.storycraft.service.impl;

import com.storycraft.domain.AttachmentDO;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.service.FileDownloadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 文件下载服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileDownloadServiceImpl implements FileDownloadService {

    private static final MediaType MEDIA_TYPE_MP4 = MediaType.valueOf("video/mp4");

    private final FileService fileService;
    private final AttachmentMapper attachmentMapper;

    @Override
    public ResponseEntity<byte[]> previewFile(String fileId, String fileName, String rangeHeader) {
        log.debug("preview request - fileId: {}", fileId);

        // 根据fileId查询附件信息
        AttachmentDO attachment = getAttachment(fileId);

        // 使用fileUrl下载文件
        byte[] content = fileService.downloadFile(attachment.getFileUrl());

        // 使用实际文件名
        String actualFileName = attachment.getFileName() != null ? attachment.getFileName() : fileName;
        MediaType mediaType = resolveMediaType(actualFileName);
        HttpHeaders headers = buildHeaders(actualFileName, mediaType, true);

        if (rangeHeader != null && !rangeHeader.isBlank()) {
            ResponseEntity<byte[]> rangeResponse = handleRangeRequest(rangeHeader, content, headers);
            if (rangeResponse != null) {
                addDownloadHeaders(rangeResponse.getHeaders());
                return rangeResponse;
            }
        }

        headers.setContentLength(content.length);
        addDownloadHeaders(headers);
        return ResponseEntity.ok().headers(headers).body(content);
    }

    @Override
    public ResponseEntity<byte[]> downloadFile(String fileId, String fileName) {
        log.debug("download request - fileId: {}", fileId);

        // 根据fileId查询附件信息
        AttachmentDO attachment = getAttachment(fileId);

        // 使用fileUrl下载文件
        byte[] content = fileService.downloadFile(attachment.getFileUrl());

        // 使用实际文件名
        String actualFileName = attachment.getFileName() != null ? attachment.getFileName() : fileName;
        MediaType mediaType = resolveMediaType(actualFileName);
        HttpHeaders headers = buildHeaders(actualFileName, mediaType, false);

        headers.setContentLength(content.length);
        addDownloadHeaders(headers);
        return ResponseEntity.ok().headers(headers).body(content);
    }

    /**
     * 根据fileId查询附件信息
     *
     * @param fileId 文件ID
     * @return 附件信息
     */
    private AttachmentDO getAttachment(String fileId) {
        try {
            Long id = Long.parseLong(fileId);
            AttachmentDO attachment = attachmentMapper.selectById(id);
            if (attachment == null) {
                throw new RuntimeException("附件不存在，ID: " + fileId);
            }
            if (attachment.getFileUrl() == null || attachment.getFileUrl().trim().isEmpty()) {
                throw new RuntimeException("附件的fileUrl为空，ID: " + fileId);
            }
            return attachment;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("文件ID格式错误: " + fileId);
        }
    }

    private ResponseEntity<byte[]> handleRangeRequest(String rangeHeader, byte[] content, HttpHeaders headers) {
        try {
            HttpRange httpRange = HttpRange.parseRanges(rangeHeader).stream().findFirst().orElse(null);
            if (httpRange == null) {
                return null;
            }

            long totalLength = content.length;
            long start = httpRange.getRangeStart(totalLength);
            long end = Math.min(httpRange.getRangeEnd(totalLength), totalLength - 1);

            if (start >= totalLength) {
                return null;
            }

            int rangeLength = (int) (end - start + 1);
            byte[] rangeContent = new byte[rangeLength];
            System.arraycopy(content, (int) start, rangeContent, 0, rangeLength);

            headers.setContentLength(rangeLength);
            headers.set(HttpHeaders.CONTENT_RANGE, String.format("bytes %d-%d/%d", start, end, totalLength));
            return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT).headers(headers).body(rangeContent);
        } catch (IllegalArgumentException ex) {
            log.warn("无效的 Range 头: {}", rangeHeader, ex);
            return null;
        }
    }

    private MediaType resolveMediaType(String fileName) {
        return MediaTypeFactory.getMediaType(fileName)
                .orElseGet(() -> {
                    if (fileName != null && fileName.toLowerCase(Locale.ROOT).endsWith(".mp4")) {
                        return MEDIA_TYPE_MP4;
                    }
                    return MediaType.APPLICATION_OCTET_STREAM;
                });
    }

    private HttpHeaders buildHeaders(String fileName, MediaType mediaType, boolean inline) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);

        ContentDisposition.Builder builder = inline
                ? ContentDisposition.inline()
                : ContentDisposition.attachment();
        headers.setContentDisposition(builder
                .filename(fileName, StandardCharsets.UTF_8)
                .build());

        // 为所有下载都启用 Range 支持
        headers.add(HttpHeaders.ACCEPT_RANGES, "bytes");
        return headers;
    }

    /**
     * 添加下载接口的响应头
     * 包括 CORS 支持和暴露必要的响应头给客户端
     *
     * @param headers HTTP响应头
     */
    private void addDownloadHeaders(HttpHeaders headers) {
        // 启用 CORS 支持
        headers.add("Access-Control-Allow-Origin", "*");
        // 暴露 Content-Length 和 Content-Range 头给客户端
        headers.add("Access-Control-Expose-Headers", "Content-Length,Content-Range");
    }
}
