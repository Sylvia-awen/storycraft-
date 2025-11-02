package com.storycraft.util.video;

import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * 字体检测工具类
 * 跨平台自动检测中文字体
 *
 * @author storycraft
 * @date 2025/10/05
 */
@Slf4j
public class FontDetector {

    /** macOS 字体路径 */
    private static final List<String> MACOS_FONT_PATHS = Arrays.asList(
            "/System/Library/Fonts/PingFang.ttc",
            "/System/Library/Fonts/STHeiti Medium.ttc",
            "/System/Library/Fonts/Hiragino Sans GB.ttc",
            "/Library/Fonts/SimHei.ttf",
            "/Library/Fonts/SimSun.ttc",
            "/Library/Fonts/STHeiti Light.ttc",
            "/Library/Fonts/Arial Unicode.ttf"
    );

    /** Linux 字体路径 */
    private static final List<String> LINUX_FONT_PATHS = Arrays.asList(
            // 用户上传的中文字体（优先级最高）
            "/usr/share/fonts/chinese/wqy-zenhei.ttc",
            "/usr/share/fonts/chinese/SimHei.ttf",
            "/usr/share/fonts/chinese/仿宋_GB2312.ttf",
            // 文泉驿字体（最常见）
            "/usr/share/fonts/truetype/wqy/wqy-microhei.ttc",
            "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc",
            "/usr/share/fonts/wqy-microhei/wqy-microhei.ttc",
            "/usr/share/fonts/wqy-zenhei/wqy-zenhei.ttc",
            "/usr/share/fonts/truetype/wqy-microhei/wqy-microhei.ttc",
            "/usr/share/fonts/truetype/wqy-zenhei/wqy-zenhei.ttc",
            // Noto 字体
            "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/opentype/noto/NotoSerifCJK-Regular.ttc",
            "/usr/share/fonts/noto-cjk/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/noto-cjk/NotoSerifCJK-Regular.ttc",
            // Droid 字体
            "/usr/share/fonts/truetype/droid/DroidSansFallbackFull.ttf",
            // 其他常见中文字体
            "/usr/share/fonts/truetype/arphic/uming.ttc",
            "/usr/share/fonts/truetype/arphic/ukai.ttc",
            "/usr/share/fonts/opentype/adobefonts/NotoSerifCJK-Regular.otf",
            // DejaVu 字体（通常可用，作为最后备选）
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/dejavu/DejaVuSans.ttf"
    );

    /** Windows 字体路径 */
    private static final List<String> WINDOWS_FONT_PATHS = Arrays.asList(
            "C:\\Windows\\Fonts\\simhei.ttf",
            "C:\\Windows\\Fonts\\simsun.ttc",
            "C:\\Windows\\Fonts\\msyh.ttc",
            "C:\\Windows\\Fonts\\msyhl.ttc",
            "C:\\Windows\\Fonts\\SimSun.ttc",
            "C:\\Windows\\Fonts\\SimFang.ttf",
            "C:\\Windows\\Fonts\\KaiTi.ttf"
    );

    /**
     * 获取中文字体路径（自动检测）
     *
     * @return 字体文件路径，如果未找到返回 null
     */
    public static String getChineseFontPath() {
        String os = System.getProperty("os.name").toLowerCase();

        List<String> fontPaths;
        if (os.contains("mac")) {
            fontPaths = MACOS_FONT_PATHS;
        } else if (os.contains("linux")) {
            fontPaths = LINUX_FONT_PATHS;
        } else if (os.contains("windows")) {
            fontPaths = WINDOWS_FONT_PATHS;
        } else {
            log.warn("未识别的操作系统: {}", os);
            return null;
        }

        for (String path : fontPaths) {
            File fontFile = new File(path);
            if (fontFile.exists()) {
                log.info("找到中文字体: {}", path);
                return path;
            }
        }

        log.warn("未找到中文字体");
        return null;
    }

    /**
     * 获取字体参数（用于 FFmpeg drawtext 滤镜）
     *
     * @return 字体参数字符串，格式: ":fontfile='/path/to/font.ttc'"
     */
    public static String getFontParameter() {
        String fontPath = getChineseFontPath();
        if (fontPath == null) {
            return "";
        }

        // 转义路径中的特殊字符
        String escapedPath = fontPath.replace("\\", "/").replace(":", "\\:");
        return ":fontfile='" + escapedPath + "'";
    }

    /**
     * 获取字体目录路径（用于 FFmpeg subtitles 滤镜）
     *
     * @return 字体目录路径，如果未找到返回 null
     */
    public static String getFontDirectory() {
        String fontPath = getChineseFontPath();
        if (fontPath == null) {
            return null;
        }

        File fontFile = new File(fontPath);
        String fontDir = fontFile.getParent();
        log.info("字体目录: {}", fontDir);
        return fontDir;
    }

    /**
     * 获取字体目录参数（用于 FFmpeg subtitles 滤镜）
     *
     * @return 字体目录参数字符串，格式: ":fontsdir='/path/to/fonts'"
     */
    public static String getFontDirectoryParameter() {
        String fontDir = getFontDirectory();
        if (fontDir == null) {
            return "";
        }

        // 转义路径中的特殊字符
        String escapedPath = fontDir.replace("\\", "/").replace(":", "\\:");
        return ":fontsdir='" + escapedPath + "'";
    }
}
