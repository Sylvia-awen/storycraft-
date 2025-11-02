package com.storycraft.remote.file.service;

import com.storycraft.common.AttachmentType;
import com.storycraft.common.GenerationStatus;
import com.storycraft.domain.AttachmentDO;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.web.dto.file.UploadFileDto;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/**
 * 文件服务抽象类
 * 提供文件上传下载的模板方法，子类实现具体的存储逻辑
 *
 * @author szzj
 * @date 2025/10/09
 */
@Slf4j
public abstract class FileService {

    protected final AttachmentMapper attachmentMapper;

    protected FileService(AttachmentMapper attachmentMapper) {
        this.attachmentMapper = attachmentMapper;
    }

    /**
     * 上传文件（简化版）
     *
     * @param userId 用户ID
     * @param file 文件字节数组
     * @param fileType 文件类型（必填）: AUDIO/VIDEO/IMAGE
     * @return 附件ID
     */
    public String uploadFile(String userId, byte[] file, String fileType) {
        // 生成文件名：如果没有文件名，使用时间戳
        String fileName = System.currentTimeMillis() + getFileExtensionByType(fileType);

        UploadFileDto dto = UploadFileDto.builder()
                .userId(userId)
                .fileBytes(file)
                .fileName(fileName)
                .fileType(fileType)
                .build();
        return uploadFile(dto);
    }

    /**
     * 上传文件（带文件名）
     *
     * @param userId 用户ID
     * @param file 文件字节数组
     * @param fileName 文件名
     * @param fileType 文件类型（必填）: AUDIO/VIDEO/IMAGE
     * @return 附件ID
     */
    public String uploadFile(String userId, byte[] file, String fileName, String fileType) {
        // 如果文件名为空或为 "unknown"，使用时间戳
        if (fileName == null || fileName.trim().isEmpty() || "unknown".equals(fileName)) {
            fileName = System.currentTimeMillis() + getFileExtensionByType(fileType);
        }

        UploadFileDto dto = UploadFileDto.builder()
                .userId(userId)
                .fileBytes(file)
                .fileName(fileName)
                .fileType(fileType)
                .build();
        return uploadFile(dto);
    }

    /**
     * 上传文件（完整版，会创建附件记录）
     *
     * @param dto 上传文件DTO
     * @return 附件ID
     */
    public String uploadFile(UploadFileDto dto) {
        // 参数校验
        validateUploadDto(dto);

        // 调用子类实现的具体存储逻辑，返回文件URL
        String fileUrl = doUploadFile(dto);

        // 保存附件记录到数据库
        Long fileId = saveAttachment(dto, fileUrl);

        log.info("附件记录保存成功 - fileId: {}, fileName: {}", fileId, dto.getFileName());

        // 返回附件ID
        return String.valueOf(fileId);
    }

    /**
     * 下载文件
     *
     * @param fileId 文件ID
     * @return 文件字节数组
     */
    public abstract byte[] downloadFile(String fileId);

    /**
     * 从URL下载文件
     *
     * @param url 文件URL
     * @return 文件字节数组
     */
    public abstract byte[] downloadFileFromUrl(String url);

    /**
     * 删除文件
     *
     * @param fileId 文件ID
     * @return 是否删除成功
     */
    public abstract boolean deleteFile(String fileId);

    /**
     * 执行实际的文件上传（由子类实现）
     *
     * @param dto 上传文件DTO
     * @return 文件URL（存储路径）
     */
    protected abstract String doUploadFile(UploadFileDto dto);

    /**
     * 获取存储类型（由子类实现）
     *
     * @return 存储类型（LOCAL/S3/OSS）
     */
    protected abstract String getStorageType();

    /**
     * 参数校验
     *
     * @param dto 上传文件DTO
     */
    private void validateUploadDto(UploadFileDto dto) {
        if (dto.getUserId() == null || dto.getUserId().trim().isEmpty()) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        if (dto.getFileBytes() == null || dto.getFileBytes().length == 0) {
            throw new IllegalArgumentException("文件内容不能为空");
        }
        if (dto.getFileName() == null || dto.getFileName().trim().isEmpty()) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        if (dto.getFileType() == null || dto.getFileType().trim().isEmpty()) {
            throw new IllegalArgumentException("文件类型不能为空");
        }
    }

    /**
     * 保存附件记录到数据库
     *
     * @param dto 上传文件DTO
     * @param fileUrl 文件URL
     * @return 附件ID
     */
    private Long saveAttachment(UploadFileDto dto, String fileUrl) {
        AttachmentDO attachment = new AttachmentDO();
        attachment.setFileName(dto.getFileName());
        attachment.setFileUrl(fileUrl);
        attachment.setFileType(dto.getFileType());
        attachment.setFileSize((long) dto.getFileBytes().length);

        // 提取文件扩展名
        String extension = extractFileExtension(dto.getFileName());
        attachment.setFileExtension(extension);

        // 可选字段
        attachment.setDuration(dto.getDuration());
        attachment.setThumbnailUrl(dto.getThumbnailUrl());
        attachment.setAttachmentType(dto.getAttachmentType());

        // 用户ID
        attachment.setUserId(dto.getUserId());
        attachment.setOrderIndex(0);

        // 状态相关
        attachment.setStatus(GenerationStatus.COMPLETED.getCode());
        attachment.setSource(AttachmentType.SOURCE_USER);
        attachment.setStorageType(getStorageType());

        // 时间戳
        attachment.setCreateTime(LocalDateTime.now());
        attachment.setUpdateTime(LocalDateTime.now());
        attachment.setDeleted(0);

        // 保存到数据库
        attachmentMapper.insert(attachment);

        return attachment.getId();
    }

    /**
     * 提取文件扩展名
     *
     * @param fileName 文件名
     * @return 扩展名（不含点）
     */
    private String extractFileExtension(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return null;
        }
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < fileName.length() - 1) {
            return fileName.substring(lastDotIndex + 1);
        }
        return null;
    }

    /**
     * 根据文件类型获取默认文件扩展名
     *
     * @param fileType 文件类型（AUDIO/VIDEO/IMAGE）
     * @return 文件扩展名（包含点）
     */
    private String getFileExtensionByType(String fileType) {
        if (fileType == null) {
            return ".bin";
        }
        switch (fileType.toUpperCase()) {
            case AttachmentType.FILE_TYPE_IMAGE:
                return ".jpg";
            case AttachmentType.FILE_TYPE_VIDEO:
                return ".mp4";
            case AttachmentType.FILE_TYPE_AUDIO:
                return ".mp3";
            default:
                return fileType;
        }
    }
}
