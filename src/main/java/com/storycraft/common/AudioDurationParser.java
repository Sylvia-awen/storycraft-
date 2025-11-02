package com.storycraft.common;

import lombok.extern.slf4j.Slf4j;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;

/**
 * 音频时长解析工具类
 * 用于从音频字节数组中解析出音频时长（毫秒）
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
public class AudioDurationParser {

    /**
     * 解析音频时长（毫秒）
     *
     * @param audioBytes 音频字节数组
     * @return 音频时长（毫秒），解析失败返回 null
     */
    public static Long parseDuration(byte[] audioBytes) {
        if (audioBytes == null || audioBytes.length == 0) {
            log.warn("音频字节数组为空，无法解析时长");
            return null;
        }

        try {
            // 从字节数组创建输入流
            ByteArrayInputStream bis = new ByteArrayInputStream(audioBytes);

            // 获取音频文件格式
            AudioFileFormat fileFormat = AudioSystem.getAudioFileFormat(bis);

            // 获取帧数和帧率
            long frames = fileFormat.getFrameLength();
            float frameRate = fileFormat.getFormat().getFrameRate();

            // 计算时长（秒）
            double durationInSeconds = frames / frameRate;

            // 转换为毫秒
            long durationInMillis = (long) (durationInSeconds * 1000);

            log.info("音频时长解析成功 - 时长: {} 毫秒 ({} 秒)", durationInMillis, durationInSeconds);
            return durationInMillis;

        } catch (Exception e) {
            log.error("解析音频时长失败", e);

            // 尝试使用简单估算（适用于MP3等格式）
            try {
                return estimateDurationByFileSize(audioBytes);
            } catch (Exception ex) {
                log.error("估算音频时长也失败", ex);
                return null;
            }
        }
    }

    /**
     * 通过文件大小估算音频时长
     * 适用于标准比特率的MP3文件
     *
     * @param audioBytes 音频字节数组
     * @return 估算的时长（毫秒）
     */
    private static Long estimateDurationByFileSize(byte[] audioBytes) {
        // 假设比特率为 128 kbps（标准MP3比特率）
        int bitrate = 128000; // bits per second

        // 文件大小（字节）
        long fileSizeInBytes = audioBytes.length;

        // 文件大小（比特）
        long fileSizeInBits = fileSizeInBytes * 8;

        // 计算时长（秒）
        double durationInSeconds = (double) fileSizeInBits / bitrate;

        // 转换为毫秒
        long durationInMillis = (long) (durationInSeconds * 1000);

        log.warn("使用文件大小估算音频时长 - 文件大小: {} 字节, 估算时长: {} 毫秒 ({} 秒)",
                fileSizeInBytes, durationInMillis, durationInSeconds);

        return durationInMillis;
    }
}
