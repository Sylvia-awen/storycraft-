package com.storycraft.common;

import com.storycraft.domain.AttachmentDO;
import com.storycraft.mapper.AttachmentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 文件URL生成工具
 *
 * @author szzj
 * @date 2025/10/09
 */
@Slf4j
@Component
public class FileUrlGenerator {

    private final AttachmentMapper attachmentMapper;
    private final HostDetector hostDetector;

    @Value("${server.port:8321}")
    private Integer serverPort;

    @Value("${app.host:}")
    private String appHost;

    public FileUrlGenerator(AttachmentMapper attachmentMapper,
                          HostDetector hostDetector) {
        this.attachmentMapper = attachmentMapper;
        this.hostDetector = hostDetector;
    }

    /**
     * 根据文件ID生成下载URL（暂不加密）
     *
     * @param fileId 文件ID
     * @return 下载URL
     */
    public String generateDownloadUrl(String fileId) {
        return generateDownloadUrl(fileId, null);
    }

    /**
     * 根据文件ID和可选文件名生成下载URL
     *
     * @param fileId   文件ID
     * @param fileName 可选文件名（若为空将查询数据库）
     * @return 下载URL
     */
    public String generateDownloadUrl(String fileId, String fileName) {
        if (fileId == null || fileId.trim().isEmpty()) {
            return null;
        }

        String host = getHost();
        String resolvedFileName = (fileName != null && !fileName.trim().isEmpty())
                ? fileName
                : getFileName(fileId);

        return String.format("http://%s:8321/storyai/file/download?fileId=%s&fileName=%s",
                host, fileId, resolvedFileName);
    }

    /**
     * 从附件表获取文件名
     *
     * @param fileId 文件ID
     * @return 文件名
     */
    private String getFileName(String fileId) {
        try {
            Long id = Long.parseLong(fileId);
            AttachmentDO attachment = attachmentMapper.selectById(id);
            if (attachment != null && attachment.getFileName() != null) {
                return attachment.getFileName();
            }
        } catch (NumberFormatException e) {
            log.warn("文件ID格式错误: {}", fileId);
        } catch (Exception e) {
            log.error("查询附件失败: fileId={}", fileId, e);
        }

        // 默认文件名
        return "file";
    }

    /**
     * 获取主机名
     * 优先级：配置文件 > 自动检测（Mac使用localhost，其他使用生产地址）
     *
     * @return 主机名
     */
    private String getHost() {
        // 如果配置了主机名，使用配置的主机名
//        if (appHost != null && !appHost.trim().isEmpty()) {
//            return appHost;
//        }

        // 使用 HostDetector 自动检测
        return hostDetector.detectHost();
    }
}
