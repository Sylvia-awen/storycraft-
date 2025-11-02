package com.storycraft.common;

import com.storycraft.domain.AttachmentDO;
import com.storycraft.mapper.AttachmentMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 附件辅助工具类
 * 提供统一的 attachment ID 到 S3 objectKey 转换方法
 *
 * @author szzj
 * @date 2025/10/19
 */
@Slf4j
@Component
@AllArgsConstructor
public class AttachmentHelper {

    private final AttachmentMapper attachmentMapper;

    /**
     * 根据 attachment ID 获取 S3 objectKey (file_url)
     *
     * @param attachmentId 附件ID
     * @return S3 objectKey
     * @throws IllegalArgumentException 如果附件不存在或fileUrl为空
     */
    public String getS3ObjectKey(String attachmentId) {
        if (attachmentId == null || attachmentId.isEmpty()) {
            throw new IllegalArgumentException("附件ID不能为空");
        }

        try {
            AttachmentDO attachment = attachmentMapper.selectById(Long.parseLong(attachmentId));
            if (attachment == null) {
                String errorMsg = String.format("附件不存在，attachmentId: %s", attachmentId);
                log.error(errorMsg);
                throw new IllegalArgumentException(errorMsg);
            }

            String s3ObjectKey = attachment.getFileUrl();
            if (s3ObjectKey == null || s3ObjectKey.isEmpty()) {
                String errorMsg = String.format("附件的file_url为空，attachmentId: %s", attachmentId);
                log.error(errorMsg);
                throw new IllegalArgumentException(errorMsg);
            }

            log.debug("获取S3对象键成功 - attachmentId: {}, objectKey: {}", attachmentId, s3ObjectKey);
            return s3ObjectKey;

        } catch (NumberFormatException e) {
            String errorMsg = String.format("无效的附件ID格式: %s", attachmentId);
            log.error(errorMsg, e);
            throw new IllegalArgumentException(errorMsg, e);
        }
    }

    /**
     * 根据 attachment ID 获取 S3 objectKey (Long类型ID)
     *
     * @param attachmentId 附件ID
     * @return S3 objectKey
     * @throws IllegalArgumentException 如果附件不存在或fileUrl为空
     */
    public String getS3ObjectKey(Long attachmentId) {
        if (attachmentId == null) {
            throw new IllegalArgumentException("附件ID不能为空");
        }

        AttachmentDO attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            String errorMsg = String.format("附件不存在，attachmentId: %d", attachmentId);
            log.error(errorMsg);
            throw new IllegalArgumentException(errorMsg);
        }

        String s3ObjectKey = attachment.getFileUrl();
        if (s3ObjectKey == null || s3ObjectKey.isEmpty()) {
            String errorMsg = String.format("附件的file_url为空，attachmentId: %d", attachmentId);
            log.error(errorMsg);
            throw new IllegalArgumentException(errorMsg);
        }

        log.debug("获取S3对象键成功 - attachmentId: {}, objectKey: {}", attachmentId, s3ObjectKey);
        return s3ObjectKey;
    }

    /**
     * 根据 attachment ID 获取附件信息
     *
     * @param attachmentId 附件ID
     * @return 附件DO对象
     * @throws IllegalArgumentException 如果附件不存在
     */
    public AttachmentDO getAttachment(String attachmentId) {
        if (attachmentId == null || attachmentId.isEmpty()) {
            throw new IllegalArgumentException("附件ID不能为空");
        }

        try {
            AttachmentDO attachment = attachmentMapper.selectById(Long.parseLong(attachmentId));
            if (attachment == null) {
                String errorMsg = String.format("附件不存在，attachmentId: %s", attachmentId);
                log.error(errorMsg);
                throw new IllegalArgumentException(errorMsg);
            }

            return attachment;

        } catch (NumberFormatException e) {
            String errorMsg = String.format("无效的附件ID格式: %s", attachmentId);
            log.error(errorMsg, e);
            throw new IllegalArgumentException(errorMsg, e);
        }
    }

    /**
     * 根据 attachment ID 获取附件信息 (Long类型ID)
     *
     * @param attachmentId 附件ID
     * @return 附件DO对象
     * @throws IllegalArgumentException 如果附件不存在
     */
    public AttachmentDO getAttachment(Long attachmentId) {
        if (attachmentId == null) {
            throw new IllegalArgumentException("附件ID不能为空");
        }

        AttachmentDO attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            String errorMsg = String.format("附件不存在，attachmentId: %d", attachmentId);
            log.error(errorMsg);
            throw new IllegalArgumentException(errorMsg);
        }

        return attachment;
    }
}
