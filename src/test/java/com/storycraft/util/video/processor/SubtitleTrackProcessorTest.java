package com.storycraft.util.video.processor;

import com.storycraft.util.video.model.SubtitleSegment;
import com.storycraft.util.video.model.SubtitleStyle;
import com.storycraft.util.video.model.VideoCompositionContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SubtitleTrackProcessorTest {

    private final SubtitleTrackProcessor processor = new SubtitleTrackProcessor();

    @Test
    void process_ShouldRemoveRolePrefixFromSubtitle(@TempDir Path tempDir) throws Exception {
        SubtitleSegment segment = SubtitleSegment.builder()
                .startTime(0L)
                .endTime(2000L)
                .content("张三： 你是谁？")
                .scriptType(2)
                .build();

        // 使用 SRT 格式来测试
        SubtitleStyle style = SubtitleStyle.builder()
                .fontSize(15)
                .maxCharsPerLine(14)
                .format("srt")
                .build();

        VideoCompositionContext context = VideoCompositionContext.builder()
                .sceneId(1L)
                .subtitleStyle(style)
                .subtitleSegments(List.of(segment))
                .build();

        Path srtFile = processor.process(context, tempDir);

        assertNotNull(srtFile);
        assertTrue(Files.exists(srtFile));

        List<String> lines = Files.readAllLines(srtFile);
        assertTrue(lines.contains("你是谁？"), "字幕内容应去除角色名");
        assertFalse(lines.contains("张三： 你是谁？"), "字幕内容不应保留角色名前缀");
    }

    @Test
    void process_ShouldSplitLongSubtitleWhenExceedingLimit(@TempDir Path tempDir) throws Exception {
        SubtitleSegment segment = SubtitleSegment.builder()
                .startTime(0L)
                .endTime(4000L)
                .content("旁白：这是一个超长的字幕文本需要拆分")
                .scriptType(2)
                .build();

        // 使用 SRT 格式来测试
        SubtitleStyle style = SubtitleStyle.builder()
                .fontSize(18)
                .maxCharsPerLine(8)
                .format("srt")
                .build();

        VideoCompositionContext context = VideoCompositionContext.builder()
                .sceneId(2L)
                .subtitleStyle(style)
                .subtitleSegments(List.of(segment))
                .build();

        Path srtFile = processor.process(context, tempDir);

        assertNotNull(srtFile);
        List<String> lines = Files.readAllLines(srtFile);

        String sanitizedContent = "这是一个超长的字幕文本需要拆分";
        String firstText = lines.get(2);
        String secondText = lines.get(6);

        assertEquals("1", lines.get(0));
        assertEquals("2", lines.get(4));
        assertEquals("00:00:00,000 --> 00:00:02,000", lines.get(1));
        assertEquals("00:00:02,000 --> 00:00:04,000", lines.get(5));
        assertTrue(firstText.length() <= 8, "单条字幕长度应受限");
        assertTrue(secondText.length() <= 8, "拆分后的字幕长度应受限");
        assertEquals(sanitizedContent, firstText + secondText, "拆分后文本应与原文一致");
    }

    @Test
    void process_ShouldGenerateAssFormatWhenSpecified(@TempDir Path tempDir) throws Exception {
        SubtitleSegment segment = SubtitleSegment.builder()
                .startTime(0L)
                .endTime(2000L)
                .content("这是一条测试字幕")
                .scriptType(2)
                .build();

        // 使用 ASS 格式的样式
        SubtitleStyle style = SubtitleStyle.builder()
                .fontSize(20)
                .maxCharsPerLine(14)
                .format("ass")
                .fontName("SimHei")
                .primaryColor("&HFFFFFF&")
                .outlineColor("&H000000&")
                .outline(2)
                .shadow(0)
                .build();

        VideoCompositionContext context = VideoCompositionContext.builder()
                .sceneId(3L)
                .subtitleStyle(style)
                .subtitleSegments(List.of(segment))
                .build();

        Path assFile = processor.process(context, tempDir);

        assertNotNull(assFile);
        assertTrue(Files.exists(assFile));
        assertTrue(assFile.toString().endsWith(".ass"), "应生成 ASS 格式文件");

        List<String> lines = Files.readAllLines(assFile);

        // 验证 ASS 文件结构
        assertTrue(lines.contains("[Script Info]"), "ASS 文件应包含 Script Info 段");
        assertTrue(lines.contains("[V4+ Styles]"), "ASS 文件应包含 V4+ Styles 段");
        assertTrue(lines.contains("[Events]"), "ASS 文件应包含 Events 段");

        // 验证样式定义
        boolean hasDefaultStyle = lines.stream()
                .anyMatch(line -> line.startsWith("Style: Default") && line.contains("SimHei"));
        assertTrue(hasDefaultStyle, "ASS 文件应包含 SimHei 字体的 Default 样式");

        // 验证字幕内容
        boolean hasSubtitleContent = lines.stream()
                .anyMatch(line -> line.contains("这是一条测试字幕") && line.startsWith("Dialogue:"));
        assertTrue(hasSubtitleContent, "ASS 文件应包含字幕内容");

        // 验证时间格式（ASS 格式：H:MM:SS.cc）
        boolean hasAssTimeFormat = lines.stream()
                .anyMatch(line -> line.matches("Dialogue:.*0:00:00\\.\\d{2}.*0:00:02\\.\\d{2}.*"));
        assertTrue(hasAssTimeFormat, "ASS 文件应使用正确的时间格式");
    }

    @Test
    void process_ShouldUseDefaultAssStyleWhenStyleIsNull(@TempDir Path tempDir) throws Exception {
        SubtitleSegment segment = SubtitleSegment.builder()
                .startTime(0L)
                .endTime(3000L)
                .content("默认样式测试")
                .scriptType(2)
                .build();

        VideoCompositionContext context = VideoCompositionContext.builder()
                .sceneId(4L)
                .subtitleSegments(List.of(segment))
                // 不设置 subtitleStyle，应使用默认的 ASS 样式
                .build();

        Path assFile = processor.process(context, tempDir);

        assertNotNull(assFile);
        assertTrue(Files.exists(assFile));

        List<String> lines = Files.readAllLines(assFile);

        // 验证默认样式
        boolean hasDefaultStyle = lines.stream()
                .anyMatch(line -> line.startsWith("Style: Default"));
        assertTrue(hasDefaultStyle, "应包含默认样式");

        // 验证字幕内容
        boolean hasContent = lines.stream()
                .anyMatch(line -> line.contains("默认样式测试"));
        assertTrue(hasContent, "应包含字幕内容");
    }

    @Test
    void process_ShouldGenerateSrtFormatWhenSpecified(@TempDir Path tempDir) throws Exception {
        SubtitleSegment segment = SubtitleSegment.builder()
                .startTime(0L)
                .endTime(2000L)
                .content("SRT 格式测试")
                .scriptType(2)
                .build();

        // 使用 SRT 格式的样式
        SubtitleStyle style = SubtitleStyle.builder()
                .fontSize(15)
                .maxCharsPerLine(14)
                .format("srt")
                .build();

        VideoCompositionContext context = VideoCompositionContext.builder()
                .sceneId(5L)
                .subtitleStyle(style)
                .subtitleSegments(List.of(segment))
                .build();

        Path srtFile = processor.process(context, tempDir);

        assertNotNull(srtFile);
        assertTrue(Files.exists(srtFile));
        assertTrue(srtFile.toString().endsWith(".srt"), "应生成 SRT 格式文件");

        List<String> lines = Files.readAllLines(srtFile);

        // 验证 SRT 文件格式
        assertEquals("1", lines.get(0), "第一行应是序列号");
        assertEquals("00:00:00,000 --> 00:00:02,000", lines.get(1), "第二行应是时间戳");
        assertEquals("SRT 格式测试", lines.get(2), "第三行应是字幕内容");
    }
}
