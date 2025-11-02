package com.storycraft.common;

import lombok.extern.slf4j.Slf4j;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * 图片校验工具类
 *
 * @author szzj
 * @date 2025/10/08
 */
@Slf4j
public class ImageValidator {

    private static final int MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final int MAX_PIXELS = 6000 * 6000; // 6000×6000 像素
    private static final int MIN_DIMENSION = 14; // 最小宽高为14px
    private static final double MIN_ASPECT_RATIO = 1.0 / 3.0; // 最小宽高比 1:3
    private static final double MAX_ASPECT_RATIO = 3.0; // 最大宽高比 3:1

    /**
     * 校验图片是否符合图生图要求
     *
     * @param imageBytes 图片字节数组
     * @param fileId 文件ID(用于日志)
     * @throws IllegalArgumentException 如果图片不符合要求
     */
    public static void validateImageForGeneration(byte[] imageBytes, String fileId) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("图片内容为空");
        }

        // 1. 检查文件大小
        if (imageBytes.length > MAX_FILE_SIZE) {
            String message = String.format("图片文件过大 - fileId: %s, size: %.2f MB, 最大限制: 10 MB",
                    fileId, imageBytes.length / (1024.0 * 1024.0));
            log.error(message);
            throw new IllegalArgumentException(message);
        }

        try {
            // 2. 读取图片并检查格式
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (image == null) {
                String message = String.format("无法读取图片或图片格式不支持 - fileId: %s, 支持的格式: jpeg、png", fileId);
                log.error(message);
                throw new IllegalArgumentException(message);
            }

            int width = image.getWidth();
            int height = image.getHeight();

            // 3. 检查宽高最小值
            if (width <= MIN_DIMENSION || height <= MIN_DIMENSION) {
                String message = String.format("图片宽高不符合要求 - fileId: %s, 宽: %d, 高: %d, 最小要求: > %d px",
                        fileId, width, height, MIN_DIMENSION);
                log.error(message);
                throw new IllegalArgumentException(message);
            }

            // 4. 检查总像素
            long totalPixels = (long) width * height;
            if (totalPixels > MAX_PIXELS) {
                String message = String.format("图片总像素超出限制 - fileId: %s, 宽: %d, 高: %d, 总像素: %d, 最大限制: %d",
                        fileId, width, height, totalPixels, MAX_PIXELS);
                log.error(message);
                throw new IllegalArgumentException(message);
            }

            // 5. 检查宽高比
            double aspectRatio = (double) width / height;
            if (aspectRatio < MIN_ASPECT_RATIO || aspectRatio > MAX_ASPECT_RATIO) {
                String message = String.format("图片宽高比不符合要求 - fileId: %s, 宽: %d, 高: %d, 宽高比: %.2f, 要求范围: [%.2f, %.2f]",
                        fileId, width, height, aspectRatio, MIN_ASPECT_RATIO, MAX_ASPECT_RATIO);
                log.error(message);
                throw new IllegalArgumentException(message);
            }

            log.info("图片校验通过 - fileId: {}, 格式: {}, 宽: {}, 高: {}, 宽高比: {}, 大小: {} MB",
                    fileId, getImageFormat(imageBytes), width, height,
                    String.format("%.2f", aspectRatio),
                    String.format("%.2f", imageBytes.length / (1024.0 * 1024.0)));

        } catch (IOException e) {
            String message = String.format("读取图片失败 - fileId: %s, error: %s", fileId, e.getMessage());
            log.error(message, e);
            throw new IllegalArgumentException(message, e);
        }
    }

    /**
     * 获取图片格式
     *
     * @param imageBytes 图片字节数组
     * @return 图片格式(jpeg/png/unknown)
     */
    public static String getImageFormat(byte[] imageBytes) {
        if (imageBytes.length < 4) {
            return "unknown";
        }

        // 检查JPEG格式 (FF D8 FF)
        if (imageBytes[0] == (byte) 0xFF && imageBytes[1] == (byte) 0xD8 && imageBytes[2] == (byte) 0xFF) {
            return "jpeg";
        }

        // 检查PNG格式 (89 50 4E 47)
        if (imageBytes[0] == (byte) 0x89 && imageBytes[1] == (byte) 0x50 &&
                imageBytes[2] == (byte) 0x4E && imageBytes[3] == (byte) 0x47) {
            return "png";
        }

        return "unknown";
    }
}
