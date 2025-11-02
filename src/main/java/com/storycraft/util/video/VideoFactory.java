package com.storycraft.util.video;

import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.util.video.model.AudioTrack;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 视频工厂类
 * 提供视频创建、编辑、合成等功能
 * 集成 FileService 支持通过 fileId 获取文件并上传结果到 AWS S3
 *
 * @author storycraft
 * @date 2025/10/05
 */
@Slf4j
@Component
public class VideoFactory {

    private final FileService fileService;

    public VideoFactory(FileService fileService) {
        this.fileService = fileService;
    }

    /** 默认视频宽度 (1080p) */
    private static final int DEFAULT_WIDTH = 1920;

    /** 默认视频高度 (1080p) */
    private static final int DEFAULT_HEIGHT = 1080;

    /** 默认帧率 */
    private static final int DEFAULT_FPS = 30;

    /** 默认背景颜色 */
    private static final String DEFAULT_BACKGROUND_COLOR = "black";

    /**
     * 创建空白视频（本地文件）
     *
     * @param duration 视频时长（秒）
     * @param outputPath 输出文件路径
     * @return 生成的视频文件路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String createBlankVideo(int duration, String outputPath)
            throws IOException, InterruptedException {
        return createBlankVideo(duration, DEFAULT_WIDTH, DEFAULT_HEIGHT, DEFAULT_FPS,
                DEFAULT_BACKGROUND_COLOR, outputPath);
    }

    /**
     * 创建空白视频并上传到 AWS S3
     *
     * @param userId 用户ID
     * @param duration 视频时长（秒）
     * @return 文件ID
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public String createBlankVideoWithUpload(String userId, int duration)
            throws IOException, InterruptedException {
        // 创建临时文件
        Path tempFile = Files.createTempFile("blank_video_", ".mp4");
        try {
            // 生成空白视频
            createBlankVideo(duration, tempFile.toString());

            // 读取文件并上传
            byte[] fileContent = Files.readAllBytes(tempFile);
            String fileId = fileService.uploadFile(userId, fileContent, com.storycraft.common.AttachmentType.FILE_TYPE_VIDEO);

            log.info("空白视频已上传 - userId: {}, fileId: {}, duration: {}秒", userId, fileId, duration);
            return fileId;

        } finally {
            // 删除临时文件
            Files.deleteIfExists(tempFile);
        }
    }

    /**
     * 创建自定义空白视频
     *
     * @param duration 视频时长（秒）
     * @param width 视频宽度
     * @param height 视频高度
     * @param fps 帧率
     * @param backgroundColor 背景颜色
     * @param outputPath 输出文件路径
     * @return 生成的视频文件路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String createBlankVideo(int duration, int width, int height, int fps,
                                          String backgroundColor, String outputPath)
            throws IOException, InterruptedException {
        if (duration <= 0) {
            throw new IllegalArgumentException("视频时长必须大于 0 秒");
        }
        if (outputPath == null || outputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("输出路径不能为空");
        }

        log.info("创建空白视频: {}秒, {}x{} @ {}fps, 背景色: {}", duration, width, height, fps, backgroundColor);

        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y",
                "-f", "lavfi",
                "-i", String.format("color=c=%s:s=%dx%d:r=%d",
                        backgroundColor, width, height, fps),
                "-f", "lavfi",
                "-i", "anullsrc=channel_layout=stereo:sample_rate=44100",
                "-t", String.valueOf(duration),
                "-c:v", "libx264",
                "-pix_fmt", "yuv420p",
                "-c:a", "aac",
                "-shortest",
                outputPath
        );

        FFmpegUtil.runCommand(cmd);
        return outputPath;
    }

    /**
     * 为视频添加字幕（从 SRT 文件）
     *
     * @param videoPath 输入视频路径
     * @param srtPath SRT 字幕文件路径
     * @param outputPath 输出视频路径
     * @return 生成的带字幕视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    private static final int DEFAULT_SUBTITLE_FONT_SIZE = 20;

    public static String addSubtitle(String videoPath, String srtPath, String outputPath)
            throws IOException, InterruptedException {
        return addSubtitle(videoPath, srtPath, outputPath, DEFAULT_SUBTITLE_FONT_SIZE);
    }

    public static String addSubtitle(String videoPath, String srtPath, String outputPath, int fontSize)
            throws IOException, InterruptedException {
        return addSubtitle(videoPath, srtPath, outputPath, fontSize, 0);
    }

    public static String addSubtitle(String videoPath, String srtPath, String outputPath, int fontSize, int offsetY)
            throws IOException, InterruptedException {
        if (videoPath == null || videoPath.trim().isEmpty()) {
            throw new IllegalArgumentException("视频路径不能为空");
        }
        if (srtPath == null || srtPath.trim().isEmpty()) {
            throw new IllegalArgumentException("SRT 字幕文件路径不能为空");
        }
        if (outputPath == null || outputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("输出路径不能为空");
        }

        // 检测字幕格式：ASS 或 SRT
        boolean isAssFormat = srtPath.toLowerCase().endsWith(".ass");

        if (isAssFormat) {
            log.info("添加 ASS 字幕: video={}, ass={}", videoPath, srtPath);
            return addAssSubtitle(videoPath, srtPath, outputPath);
        } else {
            log.info("添加 SRT 字幕: video={}, srt={}, fontSize={}, offsetY={}", videoPath, srtPath, fontSize, offsetY);
            return addSrtSubtitle(videoPath, srtPath, outputPath, fontSize, offsetY);
        }
    }

    /**
     * 添加 SRT 格式字幕
     */
    private static String addSrtSubtitle(String videoPath, String srtPath, String outputPath, int fontSize, int offsetY)
            throws IOException, InterruptedException {
        // 转义 SRT 路径
        String escapedSrtPath = srtPath.replace("\\", "/").replace(":", "\\:");

        // 获取字体目录参数
        String fontParam = FontDetector.getFontDirectoryParameter();

        int resolvedFontSize = fontSize > 0 ? fontSize : DEFAULT_SUBTITLE_FONT_SIZE;

        // 构建 force_style 参数：FontSize、颜色和垂直偏移（MarginV）
        // offsetY > 0 表示向上移动，MarginV 控制字幕距离底部的距离
        String forceStyle = String.format(":force_style='FontSize=%d,PrimaryColour=&HFFFFFF&,MarginV=%d'",
                resolvedFontSize, offsetY);

        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y",
                "-i", videoPath,
                "-vf", "subtitles=" + escapedSrtPath + fontParam + forceStyle,
                "-c:a", "copy",
                outputPath
        );

        FFmpegUtil.runCommand(cmd);
        return outputPath;
    }

    /**
     * 添加 ASS 格式字幕（包含字体信息，不依赖系统字体）
     */
    private static String addAssSubtitle(String videoPath, String assPath, String outputPath)
            throws IOException, InterruptedException {
        // 转义 ASS 路径
        String escapedAssPath = assPath.replace("\\", "/").replace(":", "\\:");

        // ASS 格式已经包含所有样式信息，FFmpeg 直接应用
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y",
                "-i", videoPath,
                "-vf", "ass=" + escapedAssPath,
                "-c:a", "copy",
                outputPath
        );

        FFmpegUtil.runCommand(cmd);
        return outputPath;
    }

    /**
     * 为视频添加字幕（从 SubtitleContentDO 列表）
     *
     * @param videoPath 输入视频路径
     * @param subtitles 字幕内容列表
     * @param outputPath 输出视频路径
     * @return 生成的带字幕视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String addSubtitle(String videoPath, List<SubtitleContentDO> subtitles, String outputPath)
            throws IOException, InterruptedException {
        // 生成临时 SRT 文件
        String tempSrtPath = outputPath.replace(".mp4", "_temp.srt");
        SubtitleUtil.generateSRT(subtitles, tempSrtPath);

        try {
            return addSubtitle(videoPath, tempSrtPath, outputPath);
        } finally {
            // 删除临时 SRT 文件
            new File(tempSrtPath).delete();
        }
    }

    /**
     * 为视频添加单条字幕
     *
     * @param videoPath 输入视频路径
     * @param startTime 开始时间（格式：\"00:01\" 或 \"0:01\"）
     * @param endTime 结束时间（格式：\"00:03\" 或 \"0:03\"）
     * @param text 字幕文本
     * @param outputPath 输出视频路径
     * @return 生成的带字幕视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String addSingleSubtitle(String videoPath, String startTime, String endTime,
                                           String text, String outputPath)
            throws IOException, InterruptedException {
        if (videoPath == null || videoPath.trim().isEmpty()) {
            throw new IllegalArgumentException("视频路径不能为空");
        }
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("字幕文本不能为空");
        }
        if (outputPath == null || outputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("输出路径不能为空");
        }

        log.info("添加单条字幕: text='{}', time={}~{}", text, startTime, endTime);

        // 将时间转换为秒数
        long startMs = SubtitleUtil.parseTimeToMillis(startTime);
        long endMs = SubtitleUtil.parseTimeToMillis(endTime);
        int startSeconds = (int) (startMs / 1000);
        int endSeconds = (int) (endMs / 1000);

        // 转义文本中的特殊字符
        String escapedText = text.replace(":", "\\:").replace("'", "\\'");

        // 获取字体参数
        String fontParam = FontDetector.getFontParameter();

        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y",
                "-i", videoPath,
                "-vf", String.format(
                        "drawtext=text='%s'%s:fontsize=24:fontcolor=white:borderw=0:shadowcolor=black@0.5:shadowx=2:shadowy=2:x=(w-text_w)/2:y=h-100:enable='between(t,%d,%d)'",
                        escapedText, fontParam, startSeconds, endSeconds
                ),
                "-c:a", "copy",
                outputPath
        );

        FFmpegUtil.runCommand(cmd);
        return outputPath;
    }

    /**
     * 在视频指定时间段插入图片
     *
     * @param videoPath 输入视频路径
     * @param imagePath 图片路径
     * @param startTime 开始时间（格式：\"00:01\" 或 \"0:01\"）
     * @param endTime 结束时间（格式：\"00:05\" 或 \"0:05\"）
     * @param outputPath 输出视频路径
     * @return 生成的视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String insertImage(String videoPath, String imagePath,
                                     String startTime, String endTime, String outputPath)
            throws IOException, InterruptedException {
        if (videoPath == null || videoPath.trim().isEmpty()) {
            throw new IllegalArgumentException("视频路径不能为空");
        }
        if (imagePath == null || imagePath.trim().isEmpty()) {
            throw new IllegalArgumentException("图片路径不能为空");
        }
        if (outputPath == null || outputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("输出路径不能为空");
        }

        log.info("插入图片: image={}, time={}~{}", imagePath, startTime, endTime);

        // 转换时间为秒数
        long startMs = SubtitleUtil.parseTimeToMillis(startTime);
        long endMs = SubtitleUtil.parseTimeToMillis(endTime);
        int startSeconds = (int) (startMs / 1000);
        int endSeconds = (int) (endMs / 1000);

        if (startSeconds >= endSeconds) {
            throw new IllegalArgumentException("开始时间必须小于结束时间");
        }

        // 获取视频总时长
        double videoDuration = FFmpegUtil.getVideoDuration(videoPath);

        if (endSeconds > videoDuration) {
            throw new IllegalArgumentException(
                    String.format("结束时间 %d 秒超过视频总时长 %.2f 秒", endSeconds, videoDuration)
            );
        }

        // 计算图片显示时长
        int imageDuration = endSeconds - startSeconds;

        // 临时目录（简化处理，使用系统临时目录）
        String tempDir = System.getProperty("java.io.tmpdir");
        String part1 = null;
        String imageVideo = tempDir + "/image_video_" + System.currentTimeMillis() + ".mp4";
        String imageVideoWithAudio = null;
        String part3 = null;

        try {
            List<String> videoParts = new ArrayList<>();

            // 1. 如果 startTime > 0，裁剪前段视频
            if (startSeconds > 0) {
                part1 = tempDir + "/part1_" + System.currentTimeMillis() + ".mp4";
                FFmpegUtil.cutVideo(videoPath, part1, "0", String.valueOf(startSeconds));
                videoParts.add(part1);
            }

            // 2. 图片转视频
            FFmpegUtil.imageToVideoMatch(imagePath, videoPath, imageVideo, imageDuration);
            imageVideoWithAudio = FFmpegUtil.addSilentAudio(imageVideo);
            videoParts.add(imageVideoWithAudio);

            // 3. 如果 endTime < 视频总时长，裁剪后段视频
            if (endSeconds < videoDuration) {
                part3 = tempDir + "/part3_" + System.currentTimeMillis() + ".mp4";
                double remainingDuration = videoDuration - endSeconds;
                FFmpegUtil.cutVideo(videoPath, part3, String.valueOf(endSeconds), String.valueOf(remainingDuration));
                videoParts.add(part3);
            }

            // 4. 拼接所有片段
            FFmpegUtil.concatVideo(videoParts, outputPath);

            return outputPath;

        } finally {
            // 清理临时文件
            if (part1 != null) FFmpegUtil.deleteFile(part1);
            if (imageVideo != null) FFmpegUtil.deleteFile(imageVideo);
            if (imageVideoWithAudio != null) FFmpegUtil.deleteFile(imageVideoWithAudio);
            if (part3 != null) FFmpegUtil.deleteFile(part3);
        }
    }

    /**
     * 在视频指定时间段插入视频片段
     *
     * @param baseVideoPath 基础视频路径
     * @param insertVideoPath 要插入的视频路径
     * @param startTime 开始时间（格式：\"00:01\" 或 \"0:01\"）
     * @param outputPath 输出视频路径
     * @return 生成的视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String insertVideo(String baseVideoPath, String insertVideoPath,
                                     String startTime, String outputPath)
            throws IOException, InterruptedException {
        if (baseVideoPath == null || baseVideoPath.trim().isEmpty()) {
            throw new IllegalArgumentException("基础视频路径不能为空");
        }
        if (insertVideoPath == null || insertVideoPath.trim().isEmpty()) {
            throw new IllegalArgumentException("插入视频路径不能为空");
        }
        if (outputPath == null || outputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("输出路径不能为空");
        }

        log.info("插入视频: insert={}, time={}", insertVideoPath, startTime);

        // 转换时间为秒数
        long startMs = SubtitleUtil.parseTimeToMillis(startTime);
        int startSeconds = (int) (startMs / 1000);

        // 获取基础视频时长
        double baseVideoDuration = FFmpegUtil.getVideoDuration(baseVideoPath);
        // 获取插入视频时长
        double insertVideoDuration = FFmpegUtil.getVideoDuration(insertVideoPath);

        if (startSeconds >= baseVideoDuration) {
            throw new IllegalArgumentException(
                    String.format("开始时间 %d 秒超过基础视频总时长 %.2f 秒", startSeconds, baseVideoDuration)
            );
        }

        // 临时目录
        String tempDir = System.getProperty("java.io.tmpdir");
        String part1 = null;
        String part3 = null;

        try {
            List<String> videoParts = new ArrayList<>();

            // 1. 裁剪前段视频（如果 startTime > 0）
            if (startSeconds > 0) {
                part1 = tempDir + "/part1_" + System.currentTimeMillis() + ".mp4";
                FFmpegUtil.cutVideo(baseVideoPath, part1, "0", String.valueOf(startSeconds));
                videoParts.add(part1);
            }

            // 2. 添加插入视频
            videoParts.add(insertVideoPath);

            // 3. 裁剪后段视频（从 startTime + insertVideoDuration 开始）
            int endSeconds = (int) (startSeconds + insertVideoDuration);
            if (endSeconds < baseVideoDuration) {
                part3 = tempDir + "/part3_" + System.currentTimeMillis() + ".mp4";
                double remainingDuration = baseVideoDuration - endSeconds;
                FFmpegUtil.cutVideo(baseVideoPath, part3, String.valueOf(endSeconds), String.valueOf(remainingDuration));
                videoParts.add(part3);
            }

            // 4. 拼接所有片段
            FFmpegUtil.concatVideo(videoParts, outputPath);

            return outputPath;

        } finally {
            // 清理临时文件
            if (part1 != null) FFmpegUtil.deleteFile(part1);
            if (part3 != null) FFmpegUtil.deleteFile(part3);
        }
    }

    /**
     * 为视频添加音频（支持多轨道混合）
     *
     * @param videoPath 视频文件路径
     * @param audioTracks 音频轨道列表
     * @param outputPath 输出视频路径
     * @return 生成的视频路径
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public static String addAudio(String videoPath, List<AudioTrack> audioTracks, String outputPath)
            throws IOException, InterruptedException {
        if (audioTracks == null || audioTracks.isEmpty()) {
            throw new IllegalArgumentException("音频轨道列表不能为空");
        }

        log.info("为视频添加 {} 个音频轨道", audioTracks.size());

        // 获取视频实际时长（毫秒）
        double videoDurationSeconds = FFmpegUtil.getVideoDuration(videoPath);
        long videoDuration = (long) (videoDurationSeconds * 1000);
        log.info("视频实际时长: {}秒 ({}ms)", videoDurationSeconds, videoDuration);

        if (audioTracks.size() == 1) {
            AudioMixerUtil.addSingleAudio(videoPath, audioTracks.get(0), outputPath);
        } else {
            AudioMixerUtil.addMultipleAudio(videoPath, audioTracks, outputPath, videoDuration);
        }

        return outputPath;
    }

    // ==================== 以下是支持 fileId 的方法 ====================

    /**
     * 通过 fileId 下载文件到临时路径
     *
     * @param fileId 文件ID
     * @param extension 文件扩展名（如 ".mp4", ".mp3"）
     * @return 临时文件路径
     * @throws IOException IO异常
     */
    private Path downloadFileById(String fileId, String extension) throws IOException {
        byte[] fileContent = fileService.downloadFile(fileId);
        Path tempFile = Files.createTempFile("download_", extension);
        Files.write(tempFile, fileContent);
        log.info("文件已下载 - fileId: {}, tempPath: {}", fileId, tempFile);
        return tempFile;
    }

    /**
     * 上传文件并返回 fileId
     *
     * @param userId 用户ID
     * @param filePath 文件路径
     * @return 文件ID
     * @throws IOException IO异常
     */
    private String uploadFileAndGetId(String userId, String filePath) throws IOException {
        byte[] fileContent = Files.readAllBytes(Path.of(filePath));
        String fileId = fileService.uploadFile(userId, fileContent, com.storycraft.common.AttachmentType.FILE_TYPE_VIDEO);
        log.info("文件已上传 - userId: {}, fileId: {}, size: {} bytes", userId, fileId, fileContent.length);
        return fileId;
    }

    /**
     * 为视频添加字幕（通过 fileId）
     *
     * @param userId 用户ID
     * @param videoFileId 视频文件ID
     * @param subtitles 字幕内容列表
     * @return 生成的视频文件ID
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public String addSubtitleWithFileId(String userId, String videoFileId, List<SubtitleContentDO> subtitles)
            throws IOException, InterruptedException {
        Path videoFile = null;
        Path outputFile = null;

        try {
            // 1. 下载视频文件
            videoFile = downloadFileById(videoFileId, ".mp4");

            // 2. 创建输出文件
            outputFile = Files.createTempFile("output_", ".mp4");

            // 3. 添加字幕
            addSubtitle(videoFile.toString(), subtitles, outputFile.toString());

            // 4. 上传结果文件
            return uploadFileAndGetId(userId, outputFile.toString());

        } finally {
            // 清理临时文件
            if (videoFile != null) Files.deleteIfExists(videoFile);
            if (outputFile != null) Files.deleteIfExists(outputFile);
        }
    }

    /**
     * 为视频添加单条字幕（通过 fileId）
     *
     * @param userId 用户ID
     * @param videoFileId 视频文件ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param text 字幕文本
     * @return 生成的视频文件ID
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public String addSingleSubtitleWithFileId(String userId, String videoFileId,
                                              String startTime, String endTime, String text)
            throws IOException, InterruptedException {
        Path videoFile = null;
        Path outputFile = null;

        try {
            videoFile = downloadFileById(videoFileId, ".mp4");
            outputFile = Files.createTempFile("output_", ".mp4");

            addSingleSubtitle(videoFile.toString(), startTime, endTime, text, outputFile.toString());

            return uploadFileAndGetId(userId, outputFile.toString());

        } finally {
            if (videoFile != null) Files.deleteIfExists(videoFile);
            if (outputFile != null) Files.deleteIfExists(outputFile);
        }
    }

    /**
     * 在视频中插入图片（通过 fileId）
     *
     * @param userId 用户ID
     * @param videoFileId 视频文件ID
     * @param imageFileId 图片文件ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 生成的视频文件ID
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public String insertImageWithFileId(String userId, String videoFileId, String imageFileId,
                                        String startTime, String endTime)
            throws IOException, InterruptedException {
        Path videoFile = null;
        Path imageFile = null;
        Path outputFile = null;

        try {
            videoFile = downloadFileById(videoFileId, ".mp4");
            imageFile = downloadFileById(imageFileId, ".jpg");
            outputFile = Files.createTempFile("output_", ".mp4");

            insertImage(videoFile.toString(), imageFile.toString(), startTime, endTime, outputFile.toString());

            return uploadFileAndGetId(userId, outputFile.toString());

        } finally {
            if (videoFile != null) Files.deleteIfExists(videoFile);
            if (imageFile != null) Files.deleteIfExists(imageFile);
            if (outputFile != null) Files.deleteIfExists(outputFile);
        }
    }

    /**
     * 在视频中插入视频片段（通过 fileId）
     *
     * @param userId 用户ID
     * @param baseVideoFileId 基础视频文件ID
     * @param insertVideoFileId 插入视频文件ID
     * @param startTime 开始时间
     * @return 生成的视频文件ID
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public String insertVideoWithFileId(String userId, String baseVideoFileId,
                                        String insertVideoFileId, String startTime)
            throws IOException, InterruptedException {
        Path baseVideoFile = null;
        Path insertVideoFile = null;
        Path outputFile = null;

        try {
            baseVideoFile = downloadFileById(baseVideoFileId, ".mp4");
            insertVideoFile = downloadFileById(insertVideoFileId, ".mp4");
            outputFile = Files.createTempFile("output_", ".mp4");

            insertVideo(baseVideoFile.toString(), insertVideoFile.toString(), startTime, outputFile.toString());

            return uploadFileAndGetId(userId, outputFile.toString());

        } finally {
            if (baseVideoFile != null) Files.deleteIfExists(baseVideoFile);
            if (insertVideoFile != null) Files.deleteIfExists(insertVideoFile);
            if (outputFile != null) Files.deleteIfExists(outputFile);
        }
    }

    /**
     * 为视频添加音频（通过 fileId）
     *
     * @param userId 用户ID
     * @param videoFileId 视频文件ID
     * @param audioTracks 音频轨道列表（需包含 audioPath 指向本地文件或 fileId）
     * @return 生成的视频文件ID
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public String addAudioWithFileId(String userId, String videoFileId, List<AudioTrack> audioTracks)
            throws IOException, InterruptedException {
        Path videoFile = null;
        Path outputFile = null;
        List<Path> audioFiles = new ArrayList<>();

        try {
            videoFile = downloadFileById(videoFileId, ".mp4");
            outputFile = Files.createTempFile("output_", ".mp4");

            // 下载所有音频文件（假设 audioPath 存储的是 fileId）
            List<AudioTrack> localAudioTracks = new ArrayList<>();
            for (AudioTrack track : audioTracks) {
                Path audioFile = downloadFileById(track.getAudioPath(), ".mp3");
                audioFiles.add(audioFile);

                // 创建新的 AudioTrack，指向本地文件
                AudioTrack localTrack = AudioTrack.builder()
                        .audioPath(audioFile.toString())
                        .startTime(track.getStartTime())
                        .endTime(track.getEndTime())
                        .volume(track.getVolume())
                        .fadeIn(track.getFadeIn())
                        .fadeOut(track.getFadeOut())
                        .loop(track.isLoop())
                        .trackType(track.getTrackType())
                        .build();
                localAudioTracks.add(localTrack);
            }

            addAudio(videoFile.toString(), localAudioTracks, outputFile.toString());

            return uploadFileAndGetId(userId, outputFile.toString());

        } finally {
            if (videoFile != null) Files.deleteIfExists(videoFile);
            if (outputFile != null) Files.deleteIfExists(outputFile);
            for (Path audioFile : audioFiles) {
                Files.deleteIfExists(audioFile);
            }
        }
    }
}
