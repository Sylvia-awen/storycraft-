package com.storycraft.remote.file.service.impl;

import com.storycraft.common.AttachmentType;
import com.storycraft.domain.AttachmentDO;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.web.dto.file.UploadFileDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 本地文件存储服务实现
 *
 * 目录结构: {root}/{userId}/{yyyy-MM-dd}/{fileUuid}
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.file-service-impl", havingValue = "local")
public class LocalFileServiceImpl extends FileService {

    @Value("${file.storage.local.path}")
    private String rootPath;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public LocalFileServiceImpl(AttachmentMapper attachmentMapper) {
        super(attachmentMapper);
    }

    @Override
    protected String doUploadFile(UploadFileDto dto) {
        try {
            // 生成文件UUID
            String fileUuid = UUID.randomUUID().toString();

            // 构建文件路径: {root}/{userId}/{yyyy-MM-dd}/{fileUuid}
            String dateStr = LocalDate.now().format(DATE_FORMATTER);
            Path dirPath = Paths.get(rootPath, dto.getUserId(), dateStr);

            // 创建目录（如果不存在）
            Files.createDirectories(dirPath);

            // 完整文件路径
            Path filePath = dirPath.resolve(fileUuid);

            // 写入文件
            Files.write(filePath, dto.getFileBytes());

            // 构建fileUrl: userId/yyyy-MM-dd/fileUuid
            String fileUrl = dto.getUserId() + "/" + dateStr + "/" + fileUuid;

            log.info("文件上传成功 - userId: {}, fileName: {}, fileUrl: {}, path: {}",
                    dto.getUserId(), dto.getFileName(), fileUrl, filePath);

            return fileUrl;

        } catch (IOException e) {
            log.error("文件上传失败 - userId: {}, fileName: {}", dto.getUserId(), dto.getFileName(), e);
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }

    @Override
    protected String getStorageType() {
        return AttachmentType.STORAGE_LOCAL;
    }

    @Override
    public byte[] downloadFile(String fileId) {
        if (fileId == null || fileId.trim().isEmpty()) {
            throw new IllegalArgumentException("文件ID不能为空");
        }

        try {

            AttachmentDO attachmentDO = attachmentMapper.selectById(Long.parseLong(fileId));
            if (attachmentDO == null) {
                throw new RuntimeException("附件不存在，ID: " + fileId);
            }
            String fileUrl = attachmentDO.getFileUrl();

            // fileId格式: userId/yyyy-MM-dd/uuid
            Path filePath = Paths.get(rootPath, fileUrl);

            // 检查文件是否存在
            if (!Files.exists(filePath)) {
                log.warn("文件不存在 - fileUrl: {}", fileUrl);
                throw new RuntimeException("文件不存在:fileUrl= " + fileUrl);
            }

            // 读取文件
            byte[] fileContent = Files.readAllBytes(filePath);

            log.info("文件下载成功 - fileUrl: {}, size: {} bytes", fileUrl, fileContent.length);

            return fileContent;

        } catch (IOException e) {
            log.error("文件下载失败 - fileId: {}", fileId, e);
            throw new RuntimeException("文件下载失败: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] downloadFileFromUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalArgumentException("URL不能为空");
        }

        try {
            log.info("开始从URL下载文件 - url: {}", url);

            URL fileUrl = new URL(url);
            HttpURLConnection connection = (HttpURLConnection) fileUrl.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(30000); // 30秒连接超时
            connection.setReadTimeout(300000);   // 5分钟读取超时

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP 响应错误 - code: " + responseCode);
            }

            // 读取文件内容
            InputStream inputStream = connection.getInputStream();
            byte[] fileContent = inputStream.readAllBytes();
            inputStream.close();
            connection.disconnect();

            log.info("文件下载成功 - url: {}, size: {} bytes", url, fileContent.length);
            return fileContent;

        } catch (Exception e) {
            log.error("从URL下载文件失败 - url: {}", url, e);
            throw new RuntimeException("从URL下载文件失败: " + e.getMessage(), e);
        }
    }

    /**
     * 删除文件（可选功能）
     *
     * @param fileId 文件ID
     * @return 是否删除成功
     */
    public boolean deleteFile(String fileId) {
        if (fileId == null || fileId.trim().isEmpty()) {
            return false;
        }

        try {
            Path filePath = Paths.get(rootPath, fileId);

            if (Files.exists(filePath)) {
                Files.delete(filePath);
                log.info("文件删除成功 - fileId: {}", fileId);
                return true;
            }

            return false;

        } catch (IOException e) {
            log.error("文件删除失败 - fileId: {}", fileId, e);
            return false;
        }
    }
}
