package com.storycraft.util.video;

import com.storycraft.domain.SubtitleContentDO;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * 字幕工具类
 * 提供字幕生成和转换功能
 *
 * @author storycraft
 * @date 2025/10/05
 */
@Slf4j
public class SubtitleUtil {

    /**
     * 从 SubtitleContentDO 列表生成 SRT 文件
     *
     * @param subtitles 字幕内容 DO 列表
     * @param outputPath 输出 SRT 文件路径
     * @throws IOException IO异常
     */
    public static void generateSRT(List<SubtitleContentDO> subtitles, String outputPath) throws IOException {
        log.info("从 SubtitleContentDO 生成 SRT 文件: {}, 字幕数: {}", outputPath, subtitles.size());

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath))) {
            for (int i = 0; i < subtitles.size(); i++) {
                SubtitleContentDO subtitle = subtitles.get(i);

                // 序号
                writer.write(String.valueOf(i + 1));
                writer.newLine();

                // 时间戳（转换格式：毫秒 -> SRT格式）
                String startTime = convertMillisecondsToSRT(subtitle.getStartTime());
                String endTime = convertMillisecondsToSRT(subtitle.getEndTime());
                writer.write(startTime + " --> " + endTime);
                writer.newLine();

                // 字幕文本
                writer.write(subtitle.getContent());
                writer.newLine();

                // 空行分隔
                writer.newLine();
            }
        }

        log.info("SRT 文件生成成功: {}", outputPath);
    }

    /**
     * 将毫秒转换为 SRT 格式时间字符串
     * 输出格式: "00:00:01,000" (HH:MM:SS,mmm)
     *
     * @param milliseconds 毫秒数
     * @return SRT 格式时间字符串
     */
    private static String convertMillisecondsToSRT(Long milliseconds) {
        if (milliseconds == null || milliseconds < 0) {
            return "00:00:00,000";
        }

        long totalMillis = milliseconds;
        long hours = totalMillis / 3600000;
        long minutes = (totalMillis % 3600000) / 60000;
        long seconds = (totalMillis % 60000) / 1000;
        long millis = totalMillis % 1000;

        return String.format("%02d:%02d:%02d,%03d", hours, minutes, seconds, millis);
    }

    /**
     * 将时间字符串转换为毫秒
     * 支持格式: "00:05" (MM:SS) 或 "00:00:05" (HH:MM:SS)
     *
     * @param timeStr 时间字符串
     * @return 毫秒数
     */
    public static long parseTimeToMillis(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            throw new IllegalArgumentException("时间字符串不能为空");
        }

        String[] parts = timeStr.split(":");
        long hours = 0;
        long minutes = 0;
        long seconds = 0;

        if (parts.length == 2) {
            // 格式: MM:SS
            minutes = Long.parseLong(parts[0].trim());
            seconds = Long.parseLong(parts[1].trim());
        } else if (parts.length == 3) {
            // 格式: HH:MM:SS
            hours = Long.parseLong(parts[0].trim());
            minutes = Long.parseLong(parts[1].trim());
            seconds = Long.parseLong(parts[2].trim());
        } else {
            throw new IllegalArgumentException("时间格式错误，应为 MM:SS 或 HH:MM:SS: " + timeStr);
        }

        return (hours * 3600 + minutes * 60 + seconds) * 1000;
    }

    /**
     * 将毫秒转换为时间字符串
     * 输出格式: "00:00:05" (HH:MM:SS)
     *
     * @param millis 毫秒数
     * @return 时间字符串
     */
    public static String formatMillisToTime(long millis) {
        long totalSeconds = millis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
}
