package com.storycraft.util.video;

import com.storycraft.util.video.model.SubtitleStyle;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 字幕格式转换工具类
 * 支持 SRT → ASS 转换，ASS 格式包含字体信息，不依赖系统字体
 *
 * @author storycraft
 * @date 2025/10/25
 */
@Slf4j
public class SubtitleConverter {

    /**
     * 将 SRT 文件转换为 ASS 格式
     * ASS 格式在文件头包含字体信息，实现跨平台字幕渲染
     *
     * @param srtPath SRT 文件路径
     * @param assPath 输出 ASS 文件路径
     * @param style   字幕样式配置
     * @throws IOException IO异常
     */
    public static void convertSrtToAss(String srtPath, String assPath, SubtitleStyle style) throws IOException {
        if (srtPath == null || srtPath.isEmpty()) {
            throw new IllegalArgumentException("SRT 文件路径不能为空");
        }
        if (assPath == null || assPath.isEmpty()) {
            throw new IllegalArgumentException("ASS 输出路径不能为空");
        }

        SubtitleStyle resolvedStyle = style != null ? style : SubtitleStyle.defaultStyle();

        log.info("开始转换 SRT 到 ASS: srt={}, ass={}, style={}",
                srtPath, assPath, resolvedStyle);

        // 读取 SRT 文件
        List<String> srtLines = Files.readAllLines(Path.of(srtPath));

        // 生成 ASS 内容
        List<String> assLines = generateAssContent(srtLines, resolvedStyle);

        // 写入 ASS 文件
        Files.write(Path.of(assPath), assLines);

        log.info("ASS 文件生成完成: {}", assPath);
    }

    /**
     * 生成 ASS 格式内容
     *
     * @param srtLines SRT 文件行内容
     * @param style    字幕样式
     * @return ASS 格式内容行列表
     */
    private static List<String> generateAssContent(List<String> srtLines, SubtitleStyle style) {
        List<String> assLines = new ArrayList<>();

        // ASS 文件头部
        assLines.add("[Script Info]");
        assLines.add("Title: Generated Subtitle");
        assLines.add("ScriptType: v4.00+");
        assLines.add("PlayResX: 1920");
        assLines.add("PlayResY: 1080");
        assLines.add("");

        // V4+ 样式部分 - 使用配置的字体或 Heiti SC
        String fontName = style.getFontName() != null ? style.getFontName() : "Heiti SC";
        assLines.add("[V4+ Styles]");
        assLines.add("Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding");

        // 定义默认样式
        // 颜色格式: &HBBGGRR& (ASS 使用 BGR 格式)
        // &HFFFFFF& = 白色 (FF=red, FF=green, FF=blue)
        // &H000000& = 黑色
        String fontSizeStr = String.valueOf(style.getFontSize());
        String primaryColor = "&HFFFFFF&";  // 白色字幕
        String outlineColor = "&H000000&";  // 黑色描边
        String backColor = "&H000000&";     // 黑色背景
        String marginV = String.valueOf(Math.abs(style.getPreviewOffsetY()));

        String styleDefinition = String.format(
                "Default,%s,%s,%s,%s,%s,%s,0,0,0,0,100,100,0,0,1,2,0,2,10,10,%s,1",
                fontName, fontSizeStr, primaryColor, primaryColor,
                outlineColor, backColor, marginV
        );
        assLines.add("Style: " + styleDefinition);
        assLines.add("");

        // 事件部分
        assLines.add("[Events]");
        assLines.add("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text");

        // 转换 SRT 事件为 ASS 事件（传入 style 参数以获取 marginV）
        convertSrtEventsToAss(srtLines, assLines, style);

        return assLines;
    }

    /**
     * 将 SRT 事件转换为 ASS 事件格式
     *
     * @param srtLines 原始 SRT 行
     * @param assLines ASS 输出行（追加事件）
     * @param style    字幕样式配置（包含 marginV）
     */
    private static void convertSrtEventsToAss(List<String> srtLines, List<String> assLines, SubtitleStyle style) {
        String startTime = null;
        String endTime = null;
        StringBuilder textBuilder = new StringBuilder();

        // 计算字幕 Y 坐标
        int marginV = style != null ? style.getPreviewOffsetY() : 0;
        int subtitleYPos = calculateSubtitleYPosition(marginV);

        for (String line : srtLines) {
            line = line.trim();

            // 跳过空行和序列号
            if (line.isEmpty() || line.matches("\\d+")) {
                // 如果找到完整的字幕块，添加到 ASS
                if (startTime != null && endTime != null && textBuilder.length() > 0) {
                    String assTime = convertTimeFormatToAss(startTime, endTime);
                    String[] times = assTime.split(" --> ");
                    if (times.length == 2) {
                        String text = textBuilder.toString().trim();
                        // 转义特殊字符
                        text = text.replace(",", "\\,");
                        String assEvent = String.format("Dialogue: 0,%s,%s,Default,,0,0,0,,{\\pos(960,%d)}%s",
                                times[0], times[1], subtitleYPos, text);
                        assLines.add(assEvent);
                    }
                }
                startTime = null;
                endTime = null;
                textBuilder = new StringBuilder();
            }
            // 时间戳行
            else if (line.contains("-->")) {
                String[] times = line.split(" --> ");
                if (times.length == 2) {
                    startTime = times[0].trim();
                    endTime = times[1].trim();
                }
            }
            // 字幕文本行
            else if (startTime != null) {
                if (textBuilder.length() > 0) {
                    textBuilder.append("\\N");  // ASS 换行符
                }
                textBuilder.append(line);
            }
        }

        // 处理最后一条字幕
        if (startTime != null && endTime != null && textBuilder.length() > 0) {
            String assTime = convertTimeFormatToAss(startTime, endTime);
            String[] times = assTime.split(" --> ");
            if (times.length == 2) {
                String text = textBuilder.toString().trim();
                text = text.replace(",", "\\,");
                String assEvent = String.format("Dialogue: 0,%s,%s,Default,,0,0,0,,{\\pos(960,%d)}%s",
                        times[0], times[1], subtitleYPos, text);
                assLines.add(assEvent);
            }
        }
    }

    /**
     * 将 SRT 时间格式转换为 ASS 时间格式
     * SRT: HH:MM:SS,mmm
     * ASS: H:MM:SS.cc (cc 是百分之几秒，即厘秒)
     *
     * @param srtStart SRT 开始时间
     * @param srtEnd   SRT 结束时间
     * @return ASS 格式时间
     */
    private static String convertTimeFormatToAss(String srtStart, String srtEnd) {
        return convertSrtTimeToAssTime(srtStart) + " --> " + convertSrtTimeToAssTime(srtEnd);
    }

    /**
     * 将单个 SRT 时间转换为 ASS 格式
     * SRT: HH:MM:SS,mmm
     * ASS: H:MM:SS.cc
     *
     * @param srtTime SRT 时间格式
     * @return ASS 时间格式
     */
    private static String convertSrtTimeToAssTime(String srtTime) {
        if (srtTime == null || srtTime.isEmpty()) {
            return "0:00:00.00";
        }

        try {
            // SRT 格式: HH:MM:SS,mmm
            String[] parts = srtTime.replace(",", ".").split(":");
            if (parts.length != 3) {
                return "0:00:00.00";
            }

            int hours = Integer.parseInt(parts[0]);
            int minutes = Integer.parseInt(parts[1]);
            String[] secondParts = parts[2].split("\\.");
            int seconds = Integer.parseInt(secondParts[0]);
            int millis = 0;

            if (secondParts.length > 1) {
                String millisStr = secondParts[1];
                // 将毫秒转换为厘秒（百分之几秒）
                if (millisStr.length() >= 2) {
                    millis = Integer.parseInt(millisStr.substring(0, 2));
                } else if (millisStr.length() == 1) {
                    millis = Integer.parseInt(millisStr) * 10;
                }
            }

            // ASS 格式: H:MM:SS.cc
            return String.format("%d:%02d:%02d.%02d", hours, minutes, seconds, millis);
        } catch (Exception e) {
            log.warn("时间转换失败: {} ", srtTime, e);
            return "0:00:00.00";
        }
    }

    /**
     * 检查文件是否是 ASS 格式
     *
     * @param filePath 文件路径
     * @return 是否为 ASS 文件
     */
    public static boolean isAssFormat(String filePath) {
        return filePath != null && filePath.toLowerCase().endsWith(".ass");
    }

    /**
     * 检查文件是否是 SRT 格式
     *
     * @param filePath 文件路径
     * @return 是否为 SRT 文件
     */
    public static boolean isSrtFormat(String filePath) {
        return filePath != null && filePath.toLowerCase().endsWith(".srt");
    }

    /**
     * 根据 marginV 计算字幕的 Y 坐标
     *
     * ASS 格式中：
     * - PlayResY = 1080（视频高度）
     * - marginV 表示字幕距离底部的像素数
     * - 计算公式：Y坐标 = 1080 - marginV
     *
     * @param marginV 字幕距离底部的像素数
     * @return 字幕的 Y 坐标
     */
    private static int calculateSubtitleYPosition(int marginV) {
        final int PLAY_RES_Y = 1080;
        int yPos = PLAY_RES_Y - marginV;

        // 确保 Y 坐标在有效范围内（防止超出边界）
        yPos = Math.max(50, Math.min(yPos, 1030));  // Y 坐标范围：50-1030

        return yPos;
    }
}