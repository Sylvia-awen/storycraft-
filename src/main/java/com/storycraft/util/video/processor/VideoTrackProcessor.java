package com.storycraft.util.video.processor;

import com.storycraft.domain.AttachmentDO;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.util.video.FFmpegUtil;
import com.storycraft.util.video.model.VideoCompositionContext;
import com.storycraft.util.video.model.VideoSegment;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 视频轨道处理器
 * 负责处理视频片段（分镜）的拼接和转换
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Component
@AllArgsConstructor
public class VideoTrackProcessor implements TrackProcessor<VideoCompositionContext> {

    private final FileService fileService;
    private final AttachmentMapper attachmentMapper;

    @Override
    public Path process(VideoCompositionContext context, Path workingDir) throws IOException, InterruptedException {
        if (!isValid(context)) {
            throw new IllegalArgumentException("视频上下文无效");
        }

        log.info("开始处理视频轨道 - sceneId: {}, 片段数: {}",
                context.getSceneId(), context.getVideoSegments().size());

        List<Path> processedSegments = new ArrayList<>();

        try {
            // 1. 下载并处理每个视频片段
            for (VideoSegment segment : context.getVideoSegments()) {
                Path segmentPath = processSegment(segment, workingDir);
                processedSegments.add(segmentPath);
            }

            // 2. 拼接所有视频片段
            Path outputVideo = workingDir.resolve("video_track.mp4");
            if (processedSegments.size() == 1) {
                // 只有一个片段，直接复制
                Files.copy(processedSegments.get(0), outputVideo);
            } else {
                // 多个片段，需要拼接
                concatVideos(processedSegments, outputVideo);
            }

            log.info("视频轨道处理完成: {}", outputVideo);
            return outputVideo;

        } finally {
            // 清理中间文件
            for (Path segment : processedSegments) {
                try {
                    Files.deleteIfExists(segment);
                } catch (IOException e) {
                    log.warn("清理临时文件失败: {}", segment, e);
                }
            }
        }
    }

    @Override
    public boolean isValid(VideoCompositionContext context) {
        return context != null && context.hasVideoSegments();
    }

    /**
     * 处理单个视频片段
     */
    private Path processSegment(VideoSegment segment, Path workingDir) throws IOException, InterruptedException {
        log.info("处理视频片段 - type: {}, fileId: {}, duration: {}ms",
                segment.getType(), segment.getFileId(), segment.getDuration());

        // 检查必要字段
        if (segment.getFileId() == null || segment.getFileId().trim().isEmpty()) {
            throw new IllegalArgumentException("视频片段缺少 fileId: " + segment);
        }

        if (segment.getDuration() == null || segment.getDuration() <= 0) {
            throw new IllegalArgumentException("视频片段时长无效: " + segment);
        }

        try {
            // 1. 根据 fileId 查询 attachment 表获取 file_url
            Long attachmentId = Long.parseLong(segment.getFileId());
            log.debug("查询视频附件信息 - attachmentId: {}", attachmentId);

            AttachmentDO attachment = attachmentMapper.selectById(attachmentId);
            if (attachment == null) {
                log.error("视频附件不存在 - attachmentId: {}", attachmentId);
                throw new IllegalArgumentException("视频附件不存在: fileId=" + segment.getFileId());
            }

            log.debug("视频附件查询成功 - id: {}, fileName: {}, fileUrl: {}, fileType: {}",
                    attachment.getId(), attachment.getFileName(), attachment.getFileUrl(), attachment.getFileType());

            if (attachment.getFileUrl() == null || attachment.getFileUrl().trim().isEmpty()) {
                log.error("视频附件的fileUrl为空 - attachmentId: {}, fileName: {}", attachmentId, attachment.getFileName());
                throw new IllegalArgumentException("视频附件的fileUrl为空: fileId=" + segment.getFileId());
            }

            // 2. 使用 file_url 下载文件
            String fileUrl = attachment.getFileUrl();
            log.info("开始下载视频文件 - attachmentId: {}, fileUrl: {}", attachmentId, fileUrl);
            byte[] fileContent = fileService.downloadFile(fileUrl);

            if (fileContent == null || fileContent.length == 0) {
                log.error("下载视频文件为空 - attachmentId: {}, fileUrl: {}", attachmentId, fileUrl);
                throw new IllegalStateException("下载的文件内容为空: fileId=" + segment.getFileId());
            }

            log.info("视频文件下载成功 - attachmentId: {}, size: {} bytes", attachmentId, fileContent.length);

            String extension = segment.getType() == VideoSegment.SegmentType.VIDEO ? ".mp4" : ".jpg";
            Path sourceFile = Files.createTempFile(workingDir, "source_", extension);
            Files.write(sourceFile, fileContent);

            // 3. 根据类型处理
            if (segment.getType() == VideoSegment.SegmentType.VIDEO) {
                // 视频片段：确保有音频轨道
                return ensureAudioTrack(sourceFile, workingDir);
            } else {
                // 图片片段：转换为视频
                return convertImageToVideo(sourceFile, segment.getDuration(), workingDir);
            }

        } catch (NumberFormatException e) {
            log.error("视频文件ID格式错误 - fileId: {}", segment.getFileId(), e);
            throw new IllegalArgumentException("视频文件ID格式错误: " + segment.getFileId(), e);
        }
    }

    /**
     * 确保视频有音频轨道（添加静音轨道如果没有）
     */
    private Path ensureAudioTrack(Path videoPath, Path workingDir) throws IOException, InterruptedException {
        // 检查是否有音频轨道
        // 简化处理：直接添加静音轨道（FFmpeg 会自动覆盖或混合）
        Path output = Files.createTempFile(workingDir, "video_audio_", ".mp4");
        String outputPath = FFmpegUtil.addSilentAudio(videoPath.toString());
        return Path.of(outputPath);
    }

    /**
     * 将图片转换为视频
     */
    private Path convertImageToVideo(Path imagePath, Long durationMs, Path workingDir)
            throws IOException, InterruptedException {
        int durationSec = (int) (durationMs / 1000);
        Path output = Files.createTempFile(workingDir, "image_video_", ".mp4");

        log.info("图片转视频: {} -> {} ({}秒)", imagePath, output, durationSec);

        // 先重新编码图片以避免格式问题
        Path cleanImage = workingDir.resolve("clean_" + imagePath.getFileName());
        try {
            // 第一步：重新编码图片为标准格式
            List<String> cleanCmd = List.of(
                    "ffmpeg", "-y",
                    "-i", imagePath.toString(),
                    "-q:v", "2",  // 高质量
                    cleanImage.toString()
            );
            FFmpegUtil.runCommand(cleanCmd);

            // 第二步：使用清理后的图片生成视频
            List<String> cmd = List.of(
                    "ffmpeg", "-y",
                    "-loop", "1",
                    "-i", cleanImage.toString(),
                    "-t", String.valueOf(durationSec),
                    "-vf", "scale=1920:1080:force_original_aspect_ratio=decrease,pad=1920:1080:(ow-iw)/2:(oh-ih)/2:black,fps=30",
                    "-c:v", "libx264",
                    "-pix_fmt", "yuv420p",
                    output.toString()
            );
            FFmpegUtil.runCommand(cmd);
        } finally {
            // 清理临时图片
            try {
                Files.deleteIfExists(cleanImage);
            } catch (IOException e) {
                log.warn("清理临时图片失败: {}", cleanImage, e);
            }
        }

        // 添加静音音轨
        String withAudio = FFmpegUtil.addSilentAudio(output.toString());
        return Path.of(withAudio);
    }

    /**
     * 拼接多个视频片段
     */
    private void concatVideos(List<Path> videoPaths, Path output) throws IOException, InterruptedException {
        log.info("拼接 {} 个视频片段", videoPaths.size());

        // 创建 concat 文件列表
        Path concatFile = output.getParent().resolve("concat_list.txt");
        List<String> lines = new ArrayList<>();
        for (Path videoPath : videoPaths) {
            lines.add("file '" + videoPath.toAbsolutePath() + "'");
        }
        Files.write(concatFile, lines);

        try {
            // 使用 FFmpeg concat
            List<String> cmd = List.of(
                    "ffmpeg", "-y",
                    "-f", "concat",
                    "-safe", "0",
                    "-i", concatFile.toString(),
                    "-c", "copy",
                    output.toString()
            );
            FFmpegUtil.runCommand(cmd);
        } finally {
            Files.deleteIfExists(concatFile);
        }
    }
}
