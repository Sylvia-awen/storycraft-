package com.storycraft.remote.file;//package com.storycraft.remote.file;
//
//import com.storycraft.remote.file.service.FileService;
//import lombok.extern.slf4j.Slf4j;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import java.nio.charset.StandardCharsets;
//
//import static org.junit.jupiter.api.Assertions.*;
//
///**
// * S3 文件服务测试
// *
// * @author szzj
// * @date 2025/10/04
// */
//@Slf4j
//@SpringBootTest
//public class S3FileServiceTest {
//
//    @Autowired
//    private FileService fileService;
//
//    @Test
//    public void testUploadAndDownload() {
//        log.info("========== 开始测试 S3 文件上传下载 ==========");
//
//        // 1. 准备测试数据
//        String userId = "test_user_001";
//        String testContent = "这是一个测试文件内容 - Test S3 File Content - " + System.currentTimeMillis();
//        byte[] fileBytes = testContent.getBytes(StandardCharsets.UTF_8);
//
//        log.info("测试数据准备完成 - userId: {}, 内容长度: {} bytes", userId, fileBytes.length);
//
//        // 2. 上传文件
//        log.info("开始上传文件...");
//        String fileId = fileService.uploadFile(userId, fileBytes);
//        assertNotNull(fileId, "文件ID不应为null");
//        log.info("文件上传成功 - fileId: {}", fileId);
//
//        // 3. 下载文件
//        log.info("开始下载文件...");
//        byte[] downloadedBytes = fileService.downloadFile(fileId);
//        assertNotNull(downloadedBytes, "下载的文件内容不应为null");
//        log.info("文件下载成功 - 下载内容长度: {} bytes", downloadedBytes.length);
//
//        // 4. 验证内容一致性
//        String downloadedContent = new String(downloadedBytes, StandardCharsets.UTF_8);
//        assertEquals(testContent, downloadedContent, "上传和下载的内容应该一致");
//        log.info("内容验证通过 - 上传和下载的内容一致");
//
//        log.info("========== S3 文件服务测试完成 ==========");
//    }
//
//    @Test
//    public void testUploadEmptyFile() {
//        log.info("========== 测试上传空文件（应抛出异常） ==========");
//
//        String userId = "test_user_002";
//        byte[] emptyBytes = new byte[0];
//
//        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
//            fileService.uploadFile(userId, emptyBytes);
//        });
//
//        log.info("成功捕获异常: {}", exception.getMessage());
//        assertTrue(exception.getMessage().contains("文件内容不能为空"));
//    }
//
//    @Test
//    public void testDownloadNonExistentFile() {
//        log.info("========== 测试下载不存在的文件（应抛出异常） ==========");
//
//        String nonExistentFileId = "non_existent_user/2025-01-01/fake-uuid-12345";
//
//        Exception exception = assertThrows(RuntimeException.class, () -> {
//            fileService.downloadFile(nonExistentFileId);
//        });
//
//        log.info("成功捕获异常: {}", exception.getMessage());
//        assertTrue(exception.getMessage().contains("文件不存在") || exception.getMessage().contains("下载失败"));
//    }
//}
