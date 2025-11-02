package com.storycraft.remote.file.service.impl;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.exception.CosServiceException;
import com.qcloud.cos.model.*;
import com.qcloud.cos.region.Region;
import com.storycraft.common.AttachmentType;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.web.dto.file.UploadFileDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 腾讯云 COS 文件存储服务实现（官方SDK）
 *
 * 对象键格式: {userId}/{yyyy-MM-dd}/{fileId}
 * 使用腾讯云官方 COS Java SDK v5 进行文件操作
 *
 * @author szzj
 * @date 2025/10/24
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.file-service-impl", havingValue = "cos")
public class COSFileServiceImpl extends FileService {

    @Value("${tencent.cos.secret-id}")
    private String secretId;

    @Value("${tencent.cos.secret-key}")
    private String secretKey;

    @Value("${tencent.cos.region}")
    private String region;

    @Value("${tencent.cos.bucket-name}")
    private String bucketName;

    @Value("${tencent.cos.app-id}")
    private String appId;

    private COSClient cosClient;
    private String bucketFullName;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public COSFileServiceImpl(AttachmentMapper attachmentMapper) {
        super(attachmentMapper);
    }

    @PostConstruct
    public void init() {
        log.info("初始化腾讯云 COS 客户端 - region: {}, bucket: {}", region, bucketName);

        try {
            // 初始化 COS 凭证
            COSCredentials credentials = new BasicCOSCredentials(secretId, secretKey);

            // 初始化客户端配置
            ClientConfig clientConfig = new ClientConfig(new Region(region));

            // 创建 COS 客户端
            cosClient = new COSClient(credentials, clientConfig);

            // 构造完整的Bucket名称（带AppId）
            // 如果bucketName已经包含AppId后缀，就直接使用；否则需要拼接
            if (bucketName.endsWith("-" + appId)) {
                bucketFullName = bucketName;
            } else {
                bucketFullName = bucketName + "-" + appId;
            }

            // 验证连接
            ensureBucketAccessible();

            log.info("腾讯云 COS 客户端初始化成功，bucket: {}", bucketFullName);

        } catch (Exception e) {
            log.warn("初始化腾讯云 COS 客户端失败，COS 功能可能不可用: {}", bucketName, e);
            // 不抛出异常，允许应用继续启动
        }
    }

    /**
     * 验证 bucket 是否可访问
     */
    private void ensureBucketAccessible() {
        try {
            log.debug("开始验证腾讯云 COS Bucket 连接...");
            log.debug("Bucket: {}, Region: {}, AppId: {}", bucketName, region, appId);

            // 尝试列出 bucket 对象，验证权限
            ListObjectsRequest listObjectsRequest = new ListObjectsRequest();
            listObjectsRequest.setBucketName(bucketFullName);
            listObjectsRequest.setMaxKeys(1);

            ObjectListing objectListing = cosClient.listObjects(listObjectsRequest);

            log.info("腾讯云 COS Bucket 连接验证成功: {}", bucketFullName);

        } catch (CosServiceException e) {
            if (e.getStatusCode() == 403) {
                log.warn("腾讯云 COS Bucket 返回 403（凭证无效或无访问权限）");
                log.info("=========== 故障排查信息 ===========");
                log.info("✗ Bucket: {}", bucketFullName);
                log.info("✗ Region: {}", region);
                log.info("✗ SecretId: {}...{}", secretId.substring(0, Math.min(5, secretId.length())),
                        secretId.substring(Math.max(0, secretId.length() - 3)));
                log.info("");
                log.info("可能的原因：");
                log.info("  1️⃣  SecretId 或 SecretKey 错误 - 请确认是否正确复制");
                log.info("  2️⃣  凭证没有访问该 Bucket 的权限 - 检查 CAM 权限配置");
                log.info("  3️⃣  系统时间同步问题 - 检查本机时间是否准确");
                log.info("  4️⃣  Bucket 名称或地域不匹配 - 确认配置");
                log.info("====================================");
            } else {
                log.warn("腾讯云 COS Bucket 验证异常，状态码: {}, 错误: {}",
                        e.getStatusCode(), e.getErrorMessage());
            }
        } catch (CosClientException e) {
            log.warn("腾讯云 COS 连接验证异常: {}", e.getMessage());
            log.debug("异常堆栈: ", e);
        }
    }

    @Override
    protected String doUploadFile(UploadFileDto dto) {
        try {
            // 生成文件UUID
            String fileUuid = UUID.randomUUID().toString();

            // 构建对象键: userId/yyyy-MM-dd/fileUuid
            String dateStr = LocalDate.now().format(DATE_FORMATTER);
            String objectKey = dto.getUserId() + "/" + dateStr + "/" + fileUuid;

            // 创建上传请求
            PutObjectRequest putObjectRequest = new PutObjectRequest(
                    bucketFullName, objectKey, new java.io.ByteArrayInputStream(dto.getFileBytes()),
                    new ObjectMetadata()
            );

            // 设置 Content-Type
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentType(getContentType(dto.getFileName()));
            metadata.setContentLength(dto.getFileBytes().length);
            putObjectRequest.setMetadata(metadata);

            // 执行上传
            PutObjectResult result = cosClient.putObject(putObjectRequest);

            if (result != null) {
                log.info("文件上传成功 - userId: {}, fileName: {}, objectKey: {}, size: {} bytes",
                        dto.getUserId(), dto.getFileName(), objectKey, dto.getFileBytes().length);
                return objectKey;
            } else {
                throw new RuntimeException("文件上传失败：返回结果为空");
            }

        } catch (CosServiceException e) {
            log.error("文件上传 COS 服务异常 - userId: {}, fileName: {}, 错误码: {}, 错误信息: {}",
                    dto.getUserId(), dto.getFileName(), e.getErrorCode(), e.getErrorMessage());
            throw new RuntimeException("文件上传失败: " + e.getErrorMessage(), e);
        } catch (CosClientException e) {
            log.error("文件上传异常 - userId: {}, fileName: {}", dto.getUserId(), dto.getFileName(), e);
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }

    @Override
    protected String getStorageType() {
        return AttachmentType.STORAGE_COS;
    }

    @Override
    public byte[] downloadFile(String fileId) {
        if (fileId == null || fileId.trim().isEmpty()) {
            throw new IllegalArgumentException("文件ID不能为空");
        }

        try {
            // fileId 即为对象键
            GetObjectRequest getObjectRequest = new GetObjectRequest(bucketFullName, fileId);
            COSObject cosObject = cosClient.getObject(getObjectRequest);

            if (cosObject != null && cosObject.getObjectContent() != null) {
                byte[] fileContent = cosObject.getObjectContent().readAllBytes();
                log.info("文件下载成功 - objectKey: {}, size: {} bytes", fileId, fileContent.length);
                return fileContent;
            } else {
                throw new RuntimeException("文件不存在: " + fileId);
            }

        } catch (CosServiceException e) {
            if (e.getStatusCode() == 404) {
                throw new RuntimeException("文件不存在: " + fileId);
            }
            log.error("文件下载 COS 服务异常 - objectKey: {}, 错误码: {}, 错误信息: {}",
                    fileId, e.getErrorCode(), e.getErrorMessage());
            throw new RuntimeException("文件下载失败: " + e.getErrorMessage(), e);
        } catch (CosClientException | IOException e) {
            log.error("文件下载异常 - objectKey: {}", fileId, e);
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
            log.error("从URL下载文件异常 - url: {}", url, e);
            throw new RuntimeException("从URL下载文件失败: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteFile(String fileId) {
        if (fileId == null || fileId.trim().isEmpty()) {
            return false;
        }

        try {
            DeleteObjectRequest deleteObjectRequest = new DeleteObjectRequest(bucketFullName, fileId);
            cosClient.deleteObject(deleteObjectRequest);
            log.info("文件删除成功 - objectKey: {}", fileId);
            return true;

        } catch (CosServiceException e) {
            if (e.getStatusCode() == 404) {
                // 文件不存在也认为删除成功
                log.info("文件不存在或已被删除 - objectKey: {}", fileId);
                return true;
            }
            log.error("文件删除 COS 服务异常 - objectKey: {}, 错误码: {}, 错误信息: {}",
                    fileId, e.getErrorCode(), e.getErrorMessage());
            return false;
        } catch (CosClientException e) {
            log.error("文件删除异常 - objectKey: {}", fileId, e);
            return false;
        }
    }

    /**
     * 根据文件名获取 Content-Type
     */
    private String getContentType(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "application/octet-stream";
        }

        String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "mp4" -> "video/mp4";
            case "webm" -> "video/webm";
            case "mp3" -> "audio/mpeg";
            case "wav" -> "audio/wav";
            case "pdf" -> "application/pdf";
            case "txt" -> "text/plain";
            default -> "application/octet-stream";
        };
    }

    @PreDestroy
    public void shutdown() {
        if (cosClient != null) {
            cosClient.shutdown();
            log.info("腾讯云 COS 客户端已关闭");
        }
    }
}
