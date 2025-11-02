package com.storycraft.util.video.pipeline;

import com.storycraft.util.video.FFmpegUtil;
import com.storycraft.util.video.model.VideoCompositionContext;
import com.storycraft.util.video.processor.AudioTrackProcessor;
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
 * 音频合成器：负责基于时间轴叠加语音与背景音乐，并输出带完整音频的视频。
 */
@Slf4j
@Component
@AllArgsConstructor
public class AudioComposer {

    private final AudioTrackProcessor audioTrackProcessor;

    /**
     * 将音频合成并写入视频。
     *
     * @param context       视频合成上下文，包含所有音频轨道信息
     * @param inputVideo    输入视频路径（通常来自 StoryboardProcessor）
     * @param workingDir    工作目录
     * @return 合成结果
     */
    public AudioCompositionResult compose(VideoCompositionContext context, Path inputVideo, Path workingDir)
            throws IOException, InterruptedException {
        if (context == null || !context.hasAudioTracks()) {
            log.info("没有音频轨道，直接返回原视频");
            return AudioCompositionResult.builder()
                    .videoWithAudio(inputVideo)
                    .temporaryFiles(new ArrayList<>())
                    .build();
        }

        List<Path> tempFiles = new ArrayList<>();
        Path mixedAudio = audioTrackProcessor.process(context, workingDir);
        if (mixedAudio == null) {
            log.warn("音频混合失败，返回原视频");
            return AudioCompositionResult.builder()
                    .videoWithAudio(inputVideo)
                    .temporaryFiles(tempFiles)
                    .build();
        }

        tempFiles.add(mixedAudio);

        Path outputVideo = workingDir.resolve("video_with_audio.mp4");
        Files.deleteIfExists(outputVideo);

        // 直接合成，不截断 - 让音频完整播放
        // 注意：不使用 -shortest，这样即使视频短于音频，音频也会完整播放（视频会显示最后一帧）
        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-i", inputVideo.toString(),
                "-i", mixedAudio.toString(),
                "-c:v", "copy",
                "-c:a", "aac",
                "-map", "0:v:0",
                "-map", "1:a:0",
                outputVideo.toString()
        );
        FFmpegUtil.runCommand(cmd);

        return AudioCompositionResult.builder()
                .mixedAudio(mixedAudio)
                .videoWithAudio(outputVideo)
                .temporaryFiles(tempFiles)
                .build();
    }

    @Data
    @Builder
    public static class AudioCompositionResult {
        private Path mixedAudio;
        private Path videoWithAudio;
        private List<Path> temporaryFiles;
    }
}
