package com.storycraft.util.video;

import com.storycraft.util.video.model.AudioTrack;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 音频混合工具类
 * 提供音频混合、音量调节、淡入淡出等功能
 *
 * @author storycraft
 * @date 2025/10/05
 */
@Slf4j
public class AudioMixerUtil {

    /**
     * 为视频添加单个音频轨道
     *
     * @param videoPath 视频文件路径
     * @param audioTrack 音频轨道
     * @param outputPath 输出视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void addSingleAudio(String videoPath, AudioTrack audioTrack, String outputPath)
            throws IOException, InterruptedException {
        log.info("为视频添加音频: video={}, audio={}", videoPath, audioTrack.getAudioPath());

        // 获取视频实际时长（毫秒）
        double videoDurationSeconds = FFmpegUtil.getVideoDuration(videoPath);
        long videoDuration = (long) (videoDurationSeconds * 1000);
        log.info("视频实际时长: {}秒 ({}ms)", videoDurationSeconds, videoDuration);

        List<String> cmd = new ArrayList<>();
        cmd.add("ffmpeg");
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(videoPath);
        cmd.add("-i");
        cmd.add(audioTrack.getAudioPath());

        // 构建音频过滤器
        String audioFilter = buildAudioFilter(audioTrack, 1, videoDuration);

        cmd.add("-filter_complex");
        cmd.add(audioFilter + "[aout]");
        cmd.add("-map");
        cmd.add("0:v");
        cmd.add("-map");
        cmd.add("[aout]");
        cmd.add("-c:v");
        cmd.add("copy");
        cmd.add("-c:a");
        cmd.add("aac");
        cmd.add(outputPath);

        FFmpegUtil.runCommand(cmd);
    }

    /**
     * 为视频添加多个音频轨道（混合）
     *
     * @param videoPath 视频文件路径
     * @param audioTracks 音频轨道列表
     * @param outputPath 输出视频路径
     * @param videoDuration 视频实际时长（毫秒），用于BGM时长调整的约束
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void addMultipleAudio(String videoPath, List<AudioTrack> audioTracks, String outputPath, long videoDuration)
            throws IOException, InterruptedException {
        if (audioTracks == null || audioTracks.isEmpty()) {
            throw new IllegalArgumentException("音频轨道列表不能为空");
        }

        log.info("为视频添加 {} 个音频轨道", audioTracks.size());

        List<String> cmd = new ArrayList<>();
        cmd.add("ffmpeg");
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(videoPath);

        // 添加所有音频输入
        for (AudioTrack track : audioTracks) {
            cmd.add("-i");
            cmd.add(track.getAudioPath());
        }

        // 构建音频过滤器（混合多个音轨）
        StringBuilder filterComplex = new StringBuilder();

        // 为每个音轨构建过滤器
        List<String> processedTracks = new ArrayList<>();
        for (int i = 0; i < audioTracks.size(); i++) {
            String trackLabel = buildAudioFilter(audioTracks.get(i), i + 1, videoDuration);
            filterComplex.append(trackLabel);
            processedTracks.add("[a" + i + "]");
        }

        // 混合所有音轨
        filterComplex.append(String.join("", processedTracks));
        filterComplex.append("amix=inputs=").append(audioTracks.size());
        filterComplex.append(":duration=longest[aout]");

        cmd.add("-filter_complex");
        cmd.add(filterComplex.toString());
        cmd.add("-map");
        cmd.add("0:v");
        cmd.add("-map");
        cmd.add("[aout]");
        cmd.add("-c:v");
        cmd.add("copy");
        cmd.add("-c:a");
        cmd.add("aac");
        cmd.add(outputPath);

        FFmpegUtil.runCommand(cmd);
    }

    /**
     * 构建单个音轨的过滤器字符串
     *
     * @param track 音频轨道
     * @param inputIndex 音频输入索引（从1开始）
     * @param videoDuration 视频实际时长（毫秒），用于BGM时长调整的约束
     * @return 过滤器字符串
     */
    private static String buildAudioFilter(AudioTrack track, int inputIndex, long videoDuration) {
        List<String> filters = new ArrayList<>();

        // BGM时长调整已在AudioTrackProcessor.adjustBgmDuration中进行，此处不再处理

        // 音频延迟（根据startTime）
        // 注意：startTime 单位是毫秒，adelay 参数也是毫秒
        if (track.getStartTime() != null && track.getStartTime() > 0) {
            // adelay 参数格式: delays=<ms>|<ms> (左声道|右声道)
            // 对于立体声音频，两个声道需要相同的延迟
            filters.add("adelay=delays=" + track.getStartTime() + "|" + track.getStartTime());
        }

        // 音量调节
        if (track.getVolume() != 1.0) {
            filters.add("volume=" + track.getVolume());
        }

        // 淡入效果（单位：秒）
        if (track.getFadeIn() > 0) {
            // 如果有 startTime，淡入从 startTime 开始
            double fadeInStart = track.getStartTime() != null ? track.getStartTime() / 1000.0 : 0.0;
            filters.add("afade=t=in:st=" + fadeInStart + ":d=" + track.getFadeIn());
        }

        // 淡出效果（单位：秒）
        if (track.getFadeOut() > 0) {
            // 如果有 endTime，计算淡出开始时间
            if (track.getEndTime() != null) {
                double fadeOutStart = (track.getEndTime() / 1000.0) - track.getFadeOut();
                filters.add("afade=t=out:st=" + fadeOutStart + ":d=" + track.getFadeOut());
            } else {
                // 否则简化处理，只设置淡出时长
                filters.add("afade=t=out:d=" + track.getFadeOut());
            }
        }

        // 构建完整过滤器
        StringBuilder filterBuilder = new StringBuilder();
        filterBuilder.append("[").append(inputIndex).append(":a]");

        if (!filters.isEmpty()) {
            filterBuilder.append(String.join(",", filters));
            filterBuilder.append("[a").append(inputIndex - 1).append("];");
        } else {
            // 如果没有任何过滤器，直接重命名标签即可
            filterBuilder.append("acopy[a").append(inputIndex - 1).append("];");
        }

        return filterBuilder.toString();
    }

    /**
     * 替换视频的音频轨道
     *
     * @param videoPath 视频文件路径
     * @param audioPath 音频文件路径
     * @param outputPath 输出视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void replaceAudio(String videoPath, String audioPath, String outputPath)
            throws IOException, InterruptedException {
        log.info("替换视频音频: video={}, audio={}", videoPath, audioPath);

        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-i", videoPath,
                "-i", audioPath,
                "-c:v", "copy",
                "-c:a", "aac",
                "-map", "0:v:0",
                "-map", "1:a:0",
                "-shortest",
                outputPath
        );

        FFmpegUtil.runCommand(cmd);
    }

    /**
     * 移除视频的音频轨道
     *
     * @param videoPath 视频文件路径
     * @param outputPath 输出视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void removeAudio(String videoPath, String outputPath)
            throws IOException, InterruptedException {
        log.info("移除视频音频: {}", videoPath);

        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-i", videoPath,
                "-c:v", "copy",
                "-an",  // 移除音频
                outputPath
        );

        FFmpegUtil.runCommand(cmd);
    }

    /**
     * 提取视频的音频轨道
     *
     * @param videoPath 视频文件路径
     * @param outputPath 输出音频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void extractAudio(String videoPath, String outputPath)
            throws IOException, InterruptedException {
        log.info("提取视频音频: {} -> {}", videoPath, outputPath);

        // 根据输出文件扩展名决定编码方式
        boolean isMp3 = outputPath.toLowerCase().endsWith(".mp3");

        List<String> cmd;
        if (isMp3) {
            // MP3格式需要重新编码
            cmd = List.of(
                    "ffmpeg", "-y",
                    "-i", videoPath,
                    "-vn",  // 移除视频
                    "-c:a", "libmp3lame",  // 使用MP3编码器
                    "-q:a", "2",  // 音质设置(0-9,越小质量越好)
                    "-ar", "44100",  // 采样率
                    "-ac", "2",  // 双声道
                    outputPath
            );
        } else {
            // 其他格式尝试直接复制
            cmd = List.of(
                    "ffmpeg", "-y",
                    "-i", videoPath,
                    "-vn",  // 移除视频
                    "-c:a", "copy",
                    outputPath
            );
        }

        FFmpegUtil.runCommand(cmd);
    }
}
