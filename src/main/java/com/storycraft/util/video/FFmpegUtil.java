package com.storycraft.util.video;

import com.storycraft.util.video.model.VideoInfo;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

/**
 * FFmpeg 工具类
 * 提供视频处理相关功能
 *
 * @author storycraft
 * @date 2025/10/05
 */
@Slf4j
public class FFmpegUtil {

    /**
     * 执行 FFmpeg 命令
     *
     * @param command FFmpeg 命令列表
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void runCommand(List<String> command) throws IOException, InterruptedException {
        log.info("执行 FFmpeg 命令: {}", String.join(" ", command));

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);
        Process process = builder.start();

        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
                log.debug(line);
            }
        }

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            log.error("FFmpeg 命令执行失败，退出码: {}，输出信息:\n{}", exitCode, output.toString());
            throw new RuntimeException("FFmpeg 命令执行失败，退出码: " + exitCode + "，详情: " + output.toString());
        }
        log.info("FFmpeg 命令执行成功");
    }

    /**
     * 获取视频信息（分辨率和帧率）
     *
     * @param videoPath 视频文件路径
     * @return VideoInfo 对象
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static VideoInfo getVideoInfo(String videoPath) throws IOException, InterruptedException {
        List<String> cmd = Arrays.asList(
                "ffprobe", "-v", "error",
                "-select_streams", "v:0",
                "-show_entries", "stream=width,height,r_frame_rate",
                "-of", "csv=p=0",
                videoPath
        );

        ProcessBuilder builder = new ProcessBuilder(cmd);
        builder.redirectErrorStream(true);
        Process process = builder.start();

        String line;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            line = reader.readLine();
        }

        process.waitFor();

        if (line == null || line.isEmpty()) {
            throw new RuntimeException("无法获取视频信息: " + videoPath);
        }

        String[] parts = line.split(",");
        int width = Integer.parseInt(parts[0].trim());
        int height = Integer.parseInt(parts[1].trim());
        String[] fpsParts = parts[2].split("/");
        double fps = Double.parseDouble(fpsParts[0]) / Double.parseDouble(fpsParts[1]);

        log.info("视频信息: {}x{} @ {} fps", width, height, fps);
        return new VideoInfo(width, height, fps);
    }

    /**
     * 获取视频时长（秒）
     *
     * @param videoPath 视频文件路径
     * @return 视频时长（秒）
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static double getVideoDuration(String videoPath) throws IOException, InterruptedException {
        List<String> cmd = Arrays.asList(
                "ffprobe", "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1",
                videoPath
        );

        ProcessBuilder builder = new ProcessBuilder(cmd);
        builder.redirectErrorStream(true);
        Process process = builder.start();

        String line;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            line = reader.readLine();
        }

        process.waitFor();

        if (line == null || line.isEmpty()) {
            throw new RuntimeException("无法获取视频时长: " + videoPath);
        }

        line = line.trim();

        // 处理 "N/A" 的情况（某些文件格式可能返回 N/A）
        if ("N/A".equalsIgnoreCase(line)) {
            log.warn("视频时长未知(N/A): {}, 假设为5秒", videoPath);
            return 5.0;  // 默认返回5秒
        }

        try {
            double duration = Double.parseDouble(line);
            log.info("视频时长: {} 秒", duration);
            return duration;
        } catch (NumberFormatException e) {
            log.error("无法解析视频时长: {}, 原始值: {}", videoPath, line);
            throw new RuntimeException("无法解析视频时长，原始值: " + line, e);
        }
    }

    /**
     * 获取音频时长（秒）
     *
     * @param audioPath 音频文件路径
     * @return 音频时长（秒）
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static double getAudioDuration(String audioPath) throws IOException, InterruptedException {
        List<String> cmd = Arrays.asList(
                "ffprobe", "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1",
                audioPath
        );

        ProcessBuilder builder = new ProcessBuilder(cmd);
        builder.redirectErrorStream(true);
        Process process = builder.start();

        String line;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            line = reader.readLine();
        }

        process.waitFor();

        if (line == null || line.isEmpty()) {
            throw new RuntimeException("无法获取音频时长: " + audioPath);
        }

        line = line.trim();

        // 处理 "N/A" 的情况
        if ("N/A".equalsIgnoreCase(line)) {
            log.warn("音频时长未知(N/A): {}, 假设为5秒", audioPath);
            return 5.0;
        }

        try {
            double duration = Double.parseDouble(line);
            log.info("音频时长: {} 秒", duration);
            return duration;
        } catch (NumberFormatException e) {
            log.error("无法解析音频时长: {}, 原始值: {}", audioPath, line);
            throw new RuntimeException("无法解析音频时长，原始值: " + line, e);
        }
    }

    /**
     * 图片转视频（自动匹配参考视频的分辨率和帧率）
     *
     * @param imagePath 图片路径
     * @param refVideo 参考视频路径
     * @param outputPath 输出视频路径
     * @param duration 视频时长（秒）
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void imageToVideoMatch(String imagePath, String refVideo, String outputPath, int duration)
            throws IOException, InterruptedException {
        VideoInfo info = getVideoInfo(refVideo);

        // 先重新编码图片以避免格式问题
        String cleanImagePath = imagePath.substring(0, imagePath.lastIndexOf(".")) + "_clean.jpg";
        try {
            // 第一步：重新编码图片
            List<String> cleanCmd = Arrays.asList(
                    "ffmpeg", "-y",
                    "-i", imagePath,
                    "-q:v", "2",
                    cleanImagePath
            );
            runCommand(cleanCmd);

            // 第二步：转视频
            // 注意：-t 必须在 -i 之前，用于限制输入流的时长
            // 当 -t 在 -i 之后时，会导致最后一秒显示黑色空白
            List<String> cmd = Arrays.asList(
                    "ffmpeg", "-y",
                    "-loop", "1",
                    "-t", String.valueOf(duration),
                    "-i", cleanImagePath,
                    "-vf", "scale=" + info.getWidth() + ":" + info.getHeight() +
                            ":force_original_aspect_ratio=decrease," +
                            "pad=" + info.getWidth() + ":" + info.getHeight() +
                            ":(ow-iw)/2:(oh-ih)/2:black,fps=" + (int) info.getFps(),
                    "-c:v", "libx264",
                    "-pix_fmt", "yuv420p",
                    outputPath
            );
            runCommand(cmd);
        } finally {
            // 清理临时文件
            deleteFile(cleanImagePath);
        }
    }

    /**
     * 裁剪视频
     *
     * @param input 输入视频路径
     * @param output 输出视频路径
     * @param startTime 开始时间（格式: "00:00:05" 或秒数 "5"）
     * @param duration 时长（格式: "00:00:10" 或秒数 "10"）
     * @return 输出视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String cutVideo(String input, String output, String startTime, String duration)
            throws IOException, InterruptedException {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y", "-i", input,
                "-ss", startTime, "-t", duration,
                "-c:v", "libx264", "-preset", "fast", "-crf", "23",
                "-c:a", "aac", "-ar", "44100", "-ac", "2",
                output
        );
        runCommand(cmd);
        return output;
    }

    /**
     * 裁剪音频
     *
     * @param input 输入音频路径
     * @param output 输出音频路径
     * @param start 开始时间（格式: "00:00:05" 或秒数 "5"）
     * @param duration 时长（格式: "00:00:10" 或秒数 "10"）
     * @return 输出音频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String cutAudio(String input, String output, String start, String duration)
            throws IOException, InterruptedException {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y",
                "-i", input,
                "-ss", start,
                "-t", duration,
                "-c", "copy",
                output
        );
        runCommand(cmd);
        return output;
    }

    /**
     * 拼接视频（视频需同格式、同编码）
     *
     * @param videos 视频文件路径列表
     * @param output 输出视频路径
     * @return 输出视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String concatVideo(List<String> videos, String output) throws IOException, InterruptedException {
        File listFile = File.createTempFile("ffmpeg_concat", ".txt");
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(listFile))) {
            for (String video : videos) {
                writer.write("file '" + video + "'\n");
            }
        }

        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i",
                listFile.getAbsolutePath(), "-c", "copy", output
        );
        runCommand(cmd);

        // 删除临时文件
        listFile.delete();
        return output;
    }

    /**
     * 给无音轨视频添加静音音轨
     *
     * @param input 输入视频路径
     * @return 输出视频路径（原文件名 + "_audio.mp4"）
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String addSilentAudio(String input) throws IOException, InterruptedException {
        String output = input.substring(0, input.lastIndexOf(".")) + "_audio.mp4";
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y", "-i", input,
                "-f", "lavfi", "-i", "anullsrc=channel_layout=stereo:sample_rate=44100",
                "-c:v", "copy", "-c:a", "aac",
                "-shortest", output
        );
        runCommand(cmd);
        return output;
    }

    /**
     * 删除文件
     *
     * @param path 文件路径
     */
    public static void deleteFile(String path) {
        try {
            Files.deleteIfExists(Paths.get(path));
            log.info("删除文件成功: {}", path);
        } catch (IOException e) {
            log.error("删除文件失败: {}, 原因: {}", path, e.getMessage());
        }
    }

    /**
     * 批量删除文件
     *
     * @param paths 文件路径列表
     */
    public static void deleteFiles(List<String> paths) {
        for (String path : paths) {
            deleteFile(path);
        }
    }

    /**
     * 提取视频首帧作为封面图片
     *
     * @param videoPath 视频文件路径
     * @param outputPath 输出图片路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void extractFirstFrame(String videoPath, String outputPath) throws IOException, InterruptedException {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y",
                "-i", videoPath,
                "-vframes", "1",  // 只提取1帧
                "-q:v", "2",      // 设置图片质量(1-31,数字越小质量越好)
                outputPath
        );
        runCommand(cmd);
        log.info("成功提取视频首帧: {} -> {}", videoPath, outputPath);
    }

    /**
     * 提取视频首帧并返回字节数组
     *
     * @param videoBytes 视频字节数组
     * @return 首帧图片字节数组
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static byte[] extractFirstFrameBytes(byte[] videoBytes) throws IOException, InterruptedException {
        // 创建临时文件
        File tempVideoFile = File.createTempFile("video_", ".mp4");
        File tempImageFile = File.createTempFile("frame_", ".jpg");

        try {
            // 写入视频数据到临时文件
            Files.write(tempVideoFile.toPath(), videoBytes);

            // 提取首帧
            extractFirstFrame(tempVideoFile.getAbsolutePath(), tempImageFile.getAbsolutePath());

            // 读取图片字节数组
            byte[] imageBytes = Files.readAllBytes(tempImageFile.toPath());
            log.info("成功提取视频首帧: {} bytes -> {} bytes", videoBytes.length, imageBytes.length);
            return imageBytes;

        } finally {
            // 清理临时文件
            tempVideoFile.delete();
            tempImageFile.delete();
        }
    }

    /**
     * 提取视频最后一帧作为封面图片
     *
     * @param videoPath 视频文件路径
     * @param outputPath 输出图片路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static void extractLastFrame(String videoPath, String outputPath) throws IOException, InterruptedException {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y",
                "-sseof", "-1",   // 从末尾倒数1秒开始
                "-i", videoPath,
                "-update", "1",   // 只输出一帧
                "-q:v", "2",      // 设置图片质量(1-31,数字越小质量越好)
                outputPath
        );
        runCommand(cmd);
        log.info("成功提取视频最后一帧: {} -> {}", videoPath, outputPath);
    }

    /**
     * 提取视频最后一帧并返回字节数组
     *
     * @param videoBytes 视频字节数组
     * @return 最后一帧图片字节数组
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static byte[] extractLastFrameBytes(byte[] videoBytes) throws IOException, InterruptedException {
        // 创建临时文件
        File tempVideoFile = File.createTempFile("video_", ".mp4");
        File tempImageFile = File.createTempFile("last_frame_", ".jpg");

        try {
            // 写入视频数据到临时文件
            Files.write(tempVideoFile.toPath(), videoBytes);

            // 提取最后一帧
            extractLastFrame(tempVideoFile.getAbsolutePath(), tempImageFile.getAbsolutePath());

            // 读取图片字节数组
            byte[] imageBytes = Files.readAllBytes(tempImageFile.toPath());
            log.info("成功提取视频最后一帧: {} bytes -> {} bytes", videoBytes.length, imageBytes.length);
            return imageBytes;

        } finally {
            // 清理临时文件
            tempVideoFile.delete();
            tempImageFile.delete();
        }
    }
}
