package com.storycraft.remote.file.service.impl;

import com.storycraft.common.AttachmentType;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.web.dto.file.UploadFileDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * AWS S3 文件存储服务实现
 *
 * 对象键格式: {userId}/{yyyy-MM-dd}/{fileId}
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.file-service-impl", havingValue = "s3")
public class S3FileServiceImpl extends FileService {

    @Value("${aws.s3.access-key}")
    private String accessKey;

    @Value("${aws.s3.secret-key}")
    private String secretKey;

    @Value("${aws.s3.region}")
    private String region;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${aws.s3.endpoint:}")
    private String endpoint;

    private S3Client s3Client;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public S3FileServiceImpl(AttachmentMapper attachmentMapper) {
        super(attachmentMapper);
    }

    @PostConstruct
    public void init() {
        log.info("初始化 S3 客户端 - region: {}, bucket: {}", region, bucketName);

        AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey, secretKey);

        var builder = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(credentials));

        // 如果配置了自定义 endpoint（例如 MinIO），则使用它
        if (endpoint != null && !endpoint.trim().isEmpty()) {
            builder.endpointOverride(URI.create(endpoint));
            log.info("使用自定义 S3 endpoint: {}", endpoint);
        }

        s3Client = builder.build();

        // 确保 bucket 存在
        ensureBucketExists();
    }

    @PreDestroy
    public void destroy() {
        if (s3Client != null) {
            s3Client.close();
            log.info("S3 客户端已关闭");
        }
    }

    /**
     * 确保 bucket 存在，不存在则创建
     */
    private void ensureBucketExists() {
        try {
            HeadBucketRequest headBucketRequest = HeadBucketRequest.builder()
                    .bucket(bucketName)
                    .build();
            s3Client.headBucket(headBucketRequest);
            log.info("S3 Bucket 已存在: {}", bucketName);
        } catch (NoSuchBucketException e) {
            log.info("S3 Bucket 不存在，开始创建: {}", bucketName);
            CreateBucketRequest createBucketRequest = CreateBucketRequest.builder()
                    .bucket(bucketName)
                    .build();
            s3Client.createBucket(createBucketRequest);
            log.info("S3 Bucket 创建成功: {}", bucketName);
        } catch (Exception e) {
            log.warn("检查/创建 S3 Bucket 失败(可能网络问题),S3功能可能不可用: {}", bucketName, e);
            // 不抛出异常,允许应用继续启动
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

            // 上传文件到 S3
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(dto.getFileBytes()));

            log.info("文件上传成功 - userId: {}, fileName: {}, objectKey: {}, size: {} bytes",
                    dto.getUserId(), dto.getFileName(), objectKey, dto.getFileBytes().length);

            return objectKey;

        } catch (Exception e) {
            log.error("文件上传失败 - userId: {}, fileName: {}", dto.getUserId(), dto.getFileName(), e);
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }

    @Override
    protected String getStorageType() {
        return AttachmentType.STORAGE_S3;
    }

    @Override
    public byte[] downloadFile(String fileId) {
        if (fileId == null || fileId.trim().isEmpty()) {
            throw new IllegalArgumentException("文件ID不能为空");
        }

        try {
            // fileId 即为 S3 对象键
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(fileId)
                    .build();

            // 下载文件
            byte[] fileContent = s3Client.getObject(getObjectRequest, ResponseTransformer.toBytes()).asByteArray();

            log.info("文件下载成功 - objectKey: {}, size: {} bytes", fileId, fileContent.length);

            return fileContent;

        } catch (NoSuchKeyException e) {
            log.warn("文件不存在 - objectKey: {}", fileId);
            throw new RuntimeException("文件不存在: " + fileId);
        } catch (Exception e) {
            log.error("文件下载失败 - objectKey: {}", fileId, e);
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
     * @param fileId 文件ID（S3 对象键）
     * @return 是否删除成功
     */
    public boolean deleteFile(String fileId) {
        if (fileId == null || fileId.trim().isEmpty()) {
            return false;
        }

        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(fileId)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);
            log.info("文件删除成功 - objectKey: {}", fileId);
            return true;

        } catch (Exception e) {
            log.error("文件删除失败 - objectKey: {}", fileId, e);
            return false;
        }
    }
}
