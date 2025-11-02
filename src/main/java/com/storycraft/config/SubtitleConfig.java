package com.storycraft.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 字幕配置
 * 从 application.yml 读取字幕相关配置
 * 支持 SRT 和 ASS 两种格式
 *
 * @author szzj
 * @date 2025/10/16
 */
@Data
@Component
@ConfigurationProperties(prefix = "subtitle")
public class SubtitleConfig {

    /**
     * 字幕字体大小（对应 FFmpeg force_style 的 FontSize）
     * 默认值：15
     */
    private int fontSize = 15;

    /**
     * 单行最大字符数，超过会自动换行
     * 默认值：14
     */
    private int maxCharsPerLine = 14;

    /**
     * 字幕距离视频底部的距离（像素）
     * 对应 FFmpeg subtitle 过滤器的 MarginV 参数
     * 默认值：0（字幕贴底部）
     * 值越大字幕越靠近底部，值为负数时字幕向上移动
     * 推荐范围：-50~50
     */
    private Integer marginV = 0;

    /**
     * 字幕格式：srt 或 ass
     * - srt: 传统 SRT 格式，依赖系统字体渲染
     * - ass: ASS 格式（推荐），包含字体信息，不依赖系统字体
     * 默认值：ass
     */
    private String format = "ass";

    /**
     * 字体名称（用于 ASS 格式）
     * 默认值：Heiti SC（fontconfig中注册的实际字体名）
     * 其他可选：Arial Unicode, Hiragino Sans GB, Songti
     */
    private String fontName = "Heiti SC";

    /**
     * 字幕颜色（ASS 格式的 BGR 十六进制颜色）
     * 默认值：&HFFFFFF&（白色）
     * 示例：
     * - &HFFFFFF& = 白色
     * - &H000000& = 黑色
     * - &H0000FF& = 红色
     * - &H00FF00& = 绿色
     * - &HFF0000& = 蓝色
     * - &H00FFFF& = 黄色
     */
    private String primaryColor = "&HFFFFFF&";

    /**
     * 字幕描边颜色（ASS 格式）
     * 默认值：&H000000&（黑色）
     */
    private String outlineColor = "&H000000&";

    /**
     * 字幕描边宽度（ASS 格式）
     * 默认值：2
     * 推荐范围：0-4（0=无边框，4=较粗边框）
     */
    private int outline = 2;

    /**
     * 字幕阴影（ASS 格式）
     * 默认值：0（无阴影）
     * 推荐范围：0-3（3=较深阴影）
     */
    private int shadow = 0;
}
