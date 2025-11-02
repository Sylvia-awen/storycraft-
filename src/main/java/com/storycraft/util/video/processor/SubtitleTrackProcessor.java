package com.storycraft.util.video.processor;

import com.storycraft.common.DialogueTextUtils;
import com.storycraft.util.video.model.SubtitleSegment;
import com.storycraft.util.video.model.SubtitleStyle;
import com.storycraft.util.video.model.VideoCompositionContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 字幕轨道处理器
 * 负责生成 SRT 字幕文件
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Component
public class SubtitleTrackProcessor implements TrackProcessor<VideoCompositionContext> {

    @Override
    public Path process(VideoCompositionContext context, Path workingDir) throws IOException, InterruptedException {
        if (!isValid(context)) {
            log.warn("字幕轨道无效，跳过处理");
            return null;
        }

        log.info("开始处理字幕轨道 - sceneId: {}, 字幕数: {}",
                context.getSceneId(), context.getSubtitleSegments().size());

        SubtitleStyle style = context.resolveSubtitleStyle();
        String format = style != null ? style.getFormat() : "ass";

        Path subtitleFile;
        if ("ass".equalsIgnoreCase(format)) {
            // 生成 ASS 字幕文件（推荐，包含字体信息）
            subtitleFile = workingDir.resolve("subtitles.ass");
            generateASS(context, subtitleFile);
        } else {
            // 生成 SRT 字幕文件（兼容模式）
            subtitleFile = workingDir.resolve("subtitles.srt");
            generateSRT(context, subtitleFile);
        }

        log.info("字幕轨道处理完成: {}", subtitleFile);
        return subtitleFile;
    }

    @Override
    public boolean isValid(VideoCompositionContext context) {
        return context != null && context.hasSubtitleSegments();
    }

    /**
     * 生成 SRT 字幕文件
     */
    private void generateSRT(VideoCompositionContext context, Path outputPath) throws IOException {
        List<String> lines = new ArrayList<>();
        List<SubtitleSegment> subtitles = context.getSubtitleSegments();

        SubtitleStyle style = context.resolveSubtitleStyle();
        log.info("字幕样式配置 - fontSize: {}, maxCharsPerLine: {}",
                style != null ? style.getFontSize() : "null",
                style != null ? style.getMaxCharsPerLine() : "null");

        int maxCharsPerLine = resolveMaxCharsPerLine(style != null ? style.getMaxCharsPerLine() : 0);
        log.info("实际使用的 maxCharsPerLine: {}", maxCharsPerLine);

        int sequence = 1;
        for (int i = 0; i < subtitles.size(); i++) {
            SubtitleSegment subtitle = subtitles.get(i);

            // 记录每条字幕的原始数据
            log.debug("字幕 #{}: startTime={}, endTime={}, content='{}'",
                    i + 1, subtitle.getStartTime(), subtitle.getEndTime(), subtitle.getContent());

            List<RenderedSubtitle> renderedSubtitles = splitSubtitle(subtitle, maxCharsPerLine);
            for (RenderedSubtitle rendered : renderedSubtitles) {
                String startTimeConverted = convertMillisecondsToSRT(rendered.startTime());
                String endTimeConverted = convertMillisecondsToSRT(rendered.endTime());

                log.debug("字幕片段 #{}: {} --> {}, text='{}'",
                        sequence, startTimeConverted, endTimeConverted, rendered.text());

                lines.add(String.valueOf(sequence));
                lines.add(startTimeConverted + " --> " + endTimeConverted);
                lines.add(rendered.text());
                lines.add("");
                sequence++;
            }
        }

        Files.write(outputPath, lines);
        log.info("生成 SRT 字幕文件: {} 条字幕片段", sequence - 1);

        // 输出生成的文件内容用于调试
        if (log.isDebugEnabled()) {
            log.debug("=== SRT文件内容 ===");
            for (int i = 0; i < Math.min(lines.size(), 20); i++) {
                log.debug("Line {}: {}", i, lines.get(i));
            }
            log.debug("===================");
        }
    }

    /**
     * 将毫秒转换为SRT标准格式: HH:MM:SS,mmm
     *
     * @param milliseconds 毫秒数
     * @return SRT格式时间字符串
     */
    private String convertMillisecondsToSRT(Long milliseconds) {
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

    private int resolveMaxCharsPerLine(int configured) {
        return configured > 0 ? configured : SubtitleStyle.defaultStyle().getMaxCharsPerLine();
    }

    private List<RenderedSubtitle> splitSubtitle(SubtitleSegment subtitle, int maxCharsPerLine) {
        List<RenderedSubtitle> result = new ArrayList<>();

        if (subtitle == null) {
            return result;
        }

        String sanitizedContent = DialogueTextUtils.removeRolePrefix(subtitle.getContent());
        if (sanitizedContent == null || sanitizedContent.trim().isEmpty()) {
            sanitizedContent = subtitle.getContent() == null ? "" : subtitle.getContent().trim();
        }
        if (sanitizedContent.isEmpty()) {
            log.debug("字幕内容为空，跳过生成: {}", subtitle);
            return result;
        }
        String trimmedContent = sanitizedContent.trim();

        long startTime = subtitle.getStartTime() != null ? subtitle.getStartTime() : 0L;
        Long endTimeOptional = subtitle.getEndTime();
        if (endTimeOptional == null || endTimeOptional <= startTime) {
            // 时长无效时，不拆分，保持原文
            log.warn("字幕时长无效，跳过拆分: start={}, end={}, content='{}'",
                    subtitle.getStartTime(), subtitle.getEndTime(), trimmedContent);
            result.add(new RenderedSubtitle(startTime, subtitle.getEndTime() == null ? startTime : subtitle.getEndTime(), trimmedContent));
            return result;
        }

        List<String> parts = splitByLength(trimmedContent, maxCharsPerLine);
        if (parts.size() <= 1) {
            result.add(new RenderedSubtitle(startTime, endTimeOptional, trimmedContent));
            return result;
        }

        long totalDuration = endTimeOptional - startTime;
        long baseDuration = totalDuration / parts.size();
        long remainder = totalDuration % parts.size();

        long cursor = startTime;
        for (int i = 0; i < parts.size(); i++) {
            long extra = i < remainder ? 1 : 0;
            long chunkEnd = (i == parts.size() - 1)
                    ? endTimeOptional
                    : cursor + baseDuration + extra;
            if (chunkEnd < cursor) {
                chunkEnd = cursor;
            }
            result.add(new RenderedSubtitle(cursor, chunkEnd, parts.get(i)));
            cursor = chunkEnd;
        }

        return result;
    }

    private List<String> splitByLength(String content, int maxCharsPerLine) {
        List<String> parts = new ArrayList<>();
        if (content == null || content.isEmpty()) {
            return parts;
        }

        int[] codePoints = content.codePoints().toArray();
        for (int i = 0; i < codePoints.length; i += maxCharsPerLine) {
            int end = Math.min(codePoints.length, i + maxCharsPerLine);
            parts.add(new String(codePoints, i, end - i));
        }
        return parts;
    }

    /**
     * 生成 ASS 字幕文件（包含字体信息，不依赖系统字体）
     */
    private void generateASS(VideoCompositionContext context, Path outputPath) throws IOException {
        List<String> lines = new ArrayList<>();
        List<SubtitleSegment> subtitles = context.getSubtitleSegments();

        SubtitleStyle style = context.resolveSubtitleStyle();
        if (style == null) {
            style = SubtitleStyle.defaultStyle();
        }

        log.info("字幕样式配置 - fontSize: {}, maxCharsPerLine: {}, previewOffsetY: {}, format: {}",
                style.getFontSize(), style.getMaxCharsPerLine(), style.getPreviewOffsetY(), style.getFormat());

        int maxCharsPerLine = resolveMaxCharsPerLine(style.getMaxCharsPerLine());

        // ASS 文件头部
        lines.add("[Script Info]");
        lines.add("Title: Generated Subtitle");
        lines.add("ScriptType: v4.00+");
        lines.add("PlayResX: 1920");
        lines.add("PlayResY: 1080");
        lines.add("");

        // V4+ 样式部分
        lines.add("[V4+ Styles]");
        lines.add("Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding");

        // 定义默认样式
        String fontName = style.getFontName() != null ? style.getFontName() : "Heiti SC";
        String fontSizeStr = String.valueOf(style.getFontSize());
        String primaryColor = style.getPrimaryColor() != null ? style.getPrimaryColor() : "&HFFFFFF&";
        String outlineColor = style.getOutlineColor() != null ? style.getOutlineColor() : "&H000000&";
        String marginV = String.valueOf(Math.abs(style.getPreviewOffsetY()));
        int outline = style.getOutline();
        int shadow = style.getShadow();

        String styleDefinition = String.format(
                "Default,%s,%s,%s,%s,%s,&H000000&,0,0,0,0,100,100,0,0,1,%d,%d,2,10,10,%s,1",
                fontName, fontSizeStr, primaryColor, primaryColor, outlineColor, outline, shadow, marginV
        );
        lines.add("Style: " + styleDefinition);
        lines.add("");

        // 事件部分
        lines.add("[Events]");
        lines.add("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text");

        // 计算字幕的 Y 坐标（根据 marginV 动态计算）
        int subtitleYPos = calculateSubtitleYPosition(style.getPreviewOffsetY());
        log.info("计算字幕 Y 坐标 - marginV: {}, 计算结果: {}", style.getPreviewOffsetY(), subtitleYPos);

        // 转换字幕为 ASS 事件
        int sequence = 1;
        for (int i = 0; i < subtitles.size(); i++) {
            SubtitleSegment subtitle = subtitles.get(i);

            log.debug("字幕 #{}: startTime={}, endTime={}, content='{}'",
                    i + 1, subtitle.getStartTime(), subtitle.getEndTime(), subtitle.getContent());

            List<RenderedSubtitle> renderedSubtitles = splitSubtitle(subtitle, maxCharsPerLine);
            for (RenderedSubtitle rendered : renderedSubtitles) {
                String assTime = convertMillisecondsToASS(rendered.startTime(), rendered.endTime());
                String[] times = assTime.split(" --> ");
                if (times.length == 2) {
                    String text = rendered.text().trim();
                    // 转义特殊字符
                    text = text.replace(",", "\\,");
                    // 在 ASS 中使用 \N 表示换行，使用计算的 Y 坐标
                    String assEvent = String.format("Dialogue: 0,%s,%s,Default,,0,0,0,,{\\pos(960,%d)}%s",
                            times[0], times[1], subtitleYPos, text);
                    lines.add(assEvent);

                    log.debug("字幕片段 #{}: {} --> {}, text='{}', pos(960,{})",
                            sequence, times[0], times[1], text, subtitleYPos);
                    sequence++;
                }
            }
        }

        Files.write(outputPath, lines);
        log.info("生成 ASS 字幕文件: {} 条字幕片段", sequence - 1);

        // 输出生成的文件内容用于调试
        if (log.isDebugEnabled()) {
            log.debug("=== ASS文件内容 ===");
            for (int i = 0; i < Math.min(lines.size(), 20); i++) {
                log.debug("Line {}: {}", i, lines.get(i));
            }
            log.debug("===================");
        }
    }

    /**
     * 将毫秒转换为 ASS 标准格式: H:MM:SS.cc
     * 其中 cc 是厘秒（百分之几秒）
     *
     * @param startMs 开始时间（毫秒）
     * @param endMs   结束时间（毫秒）
     * @return ASS 格式时间字符串
     */
    private String convertMillisecondsToASS(Long startMs, Long endMs) {
        if (startMs == null || startMs < 0) startMs = 0L;
        if (endMs == null || endMs < 0) endMs = 0L;

        return convertSingleTimeToASS(startMs) + " --> " + convertSingleTimeToASS(endMs);
    }

    /**
     * 将单个毫秒值转换为 ASS 时间格式
     *
     * @param ms 毫秒数
     * @return ASS 格式时间 (H:MM:SS.cc)
     */
    private String convertSingleTimeToASS(Long ms) {
        if (ms == null || ms < 0) {
            return "0:00:00.00";
        }

        long hours = ms / 3600000;
        long minutes = (ms % 3600000) / 60000;
        long seconds = (ms % 60000) / 1000;
        long centiseconds = (ms % 1000) / 10;  // 转换毫秒为厘秒

        return String.format("%d:%02d:%02d.%02d", hours, minutes, seconds, centiseconds);
    }

    /**
     * 根据 marginV 计算字幕的 Y 坐标
     *
     * ASS 格式中：
     * - PlayResY = 1080（视频高度）
     * - marginV 表示字幕距离底部的像素数
     * - 计算公式：Y坐标 = 1080 - marginV
     *
     * 例如：
     * - marginV = 0   → Y坐标 = 1080（贴底部）
     * - marginV = 108 → Y坐标 = 972（距离底部约10%）
     * - marginV = 500 → Y坐标 = 580（距离底部约46%）
     *
     * @param marginV 字幕距离底部的像素数
     * @return 字幕的 Y 坐标
     */
    private int calculateSubtitleYPosition(int marginV) {
        final int PLAY_RES_Y = 1080;
        int yPos = PLAY_RES_Y - marginV;

        // 确保 Y 坐标在有效范围内（防止超出边界）
        yPos = Math.max(50, Math.min(yPos, 1030));  // Y 坐标范围：50-1030

        return yPos;
    }

    private record RenderedSubtitle(Long startTime, Long endTime, String text) {}
}
