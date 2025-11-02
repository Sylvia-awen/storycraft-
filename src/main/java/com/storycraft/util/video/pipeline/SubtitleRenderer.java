package com.storycraft.util.video.pipeline;

import com.storycraft.config.SubtitleConfig;
import com.storycraft.util.video.VideoFactory;
import com.storycraft.util.video.model.VideoCompositionContext;
import com.storycraft.util.video.model.SubtitleStyle;
import com.storycraft.util.video.processor.SubtitleTrackProcessor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 字幕渲染器：负责生成字幕轨道并烧录到视频画面。
 */
@Slf4j
@Component
@AllArgsConstructor
public class SubtitleRenderer {

    private final SubtitleTrackProcessor subtitleTrackProcessor;

    /**
     * 为视频添加字幕。
     *
     * @param context    视频合成上下文
     * @param inputVideo 输入视频路径
     * @param workingDir 工作目录
     * @return 渲染结果
     */
    public SubtitleRenderResult render(VideoCompositionContext context, Path inputVideo, Path workingDir)
            throws IOException, InterruptedException {
        if (context == null || !context.hasSubtitleSegments()) {
            log.info("没有字幕信息，保持原视频");
            return SubtitleRenderResult.builder()
                    .videoWithSubtitle(inputVideo)
                    .temporaryFiles(new ArrayList<>())
                    .build();
        }

        List<Path> tempFiles = new ArrayList<>();
        Path srtFile = subtitleTrackProcessor.process(context, workingDir);
        if (srtFile == null || !Files.exists(srtFile)) {
            log.warn("字幕文件生成失败，返回原视频");
            return SubtitleRenderResult.builder()
                    .videoWithSubtitle(inputVideo)
                    .temporaryFiles(tempFiles)
                    .build();
        }

        tempFiles.add(srtFile);

        Path outputVideo = workingDir.resolve("video_with_subtitle.mp4");
        Files.deleteIfExists(outputVideo);
        SubtitleStyle style = context != null ? context.resolveSubtitleStyle() : SubtitleStyle.defaultStyle();
        int fontSize = style != null ? style.getFontSize() : SubtitleStyle.defaultStyle().getFontSize();

        // 获取字幕垂直偏移量（从 SubtitleStyle 中获取）
        // previewOffsetY > 0 表示向上移动，< 0 表示向下移动
        int offsetY = style != null ? style.getPreviewOffsetY() : 0;

        log.info("字幕渲染参数 - fontSize: {}, offsetY(字幕偏移): {}", fontSize, offsetY);
        VideoFactory.addSubtitle(inputVideo.toString(), srtFile.toString(), outputVideo.toString(), fontSize, offsetY);

        return SubtitleRenderResult.builder()
                .subtitleFile(srtFile)
                .videoWithSubtitle(outputVideo)
                .temporaryFiles(tempFiles)
                .build();
    }

    @Data
    @Builder
    public static class SubtitleRenderResult {
        private Path subtitleFile;
        private Path videoWithSubtitle;
        private List<Path> temporaryFiles;
    }
}
