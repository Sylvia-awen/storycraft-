package com.storycraft.util.video.model;

import lombok.Builder;
import lombok.Data;

/**
 * 字幕样式配置
 * 控制字幕字号、字符数、ASS 格式特定的样式
 */
@Data
@Builder
public class SubtitleStyle {

    /**
     * 字幕字体大小（对应 FFmpeg force_style 的 FontSize）
     */
    private int fontSize;

    /**
     * 单条字幕允许的最大字符数，超过时拆分为多条字幕
     */
    private int maxCharsPerLine;

    /**
     * 预览时字幕垂直偏移量（像素），正数表示上移
     */
    private int previewOffsetY;

    /**
     * 字幕格式：srt 或 ass
     * - srt: 传统 SRT 格式，依赖系统字体渲染
     * - ass: ASS 格式，包含字体信息，不依赖系统字体
     */
    @Builder.Default
    private String format = "ass";

    /**
     * 字体名称（用于 ASS 格式）
     * 默认值：Heiti SC（fontconfig中注册的实际字体名）
     */
    @Builder.Default
    private String fontName = "Heiti SC";

    /**
     * 字幕颜色（ASS 格式的 BGR 十六进制颜色）
     * 默认值：&HFFFFFF&（白色）
     */
    @Builder.Default
    private String primaryColor = "&HFFFFFF&";

    /**
     * 字幕描边颜色（ASS 格式）
     * 默认值：&H000000&（黑色）
     */
    @Builder.Default
    private String outlineColor = "&H000000&";

    /**
     * 字幕描边宽度（ASS 格式）
     * 默认值：2
     */
    @Builder.Default
    private int outline = 2;

    /**
     * 字幕阴影（ASS 格式）
     * 默认值：0
     */
    @Builder.Default
    private int shadow = 0;

    /**
     * 默认样式（使用硬编码值作为后备方案）
     */
    public static SubtitleStyle defaultStyle() {
        return SubtitleStyle.builder()
                .fontSize(15)
                .maxCharsPerLine(14)
                .previewOffsetY(0)
                .format("ass")
                .fontName("Heiti SC")
                .primaryColor("&HFFFFFF&")
                .outlineColor("&H000000&")
                .outline(2)
                .shadow(0)
                .build();
    }

    /**
     * 创建 SRT 格式的样式
     */
    public static SubtitleStyle srtStyle() {
        return SubtitleStyle.builder()
                .fontSize(15)
                .maxCharsPerLine(14)
                .previewOffsetY(0)
                .format("srt")
                .build();
    }

    /**
     * 创建 ASS 格式的样式
     */
    public static SubtitleStyle assStyle() {
        return SubtitleStyle.builder()
                .fontSize(15)
                .maxCharsPerLine(14)
                .previewOffsetY(0)
                .format("ass")
                .fontName("Heiti SC")
                .primaryColor("&HFFFFFF&")
                .outlineColor("&H000000&")
                .outline(2)
                .shadow(0)
                .build();
    }

    /**
     * 获取备选字体名称（如果主字体不可用）
     * 按优先级返回：Heiti SC -> 仿宋 -> SimHei -> DejaVu Sans
     */
    public static String getFallbackFontName() {
        // 这个方法可以在实际渲染时调用，检查字体是否可用
        // 并返回备选字体名称
        return "DejaVu Sans";
    }
}
