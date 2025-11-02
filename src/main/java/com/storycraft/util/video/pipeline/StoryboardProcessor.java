package com.storycraft.util.video.pipeline;

import com.storycraft.domain.AttachmentDO;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.util.video.FFmpegUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 分镜处理器，负责构建完整时间轴并生成与之对应的视频片段序列。
 */
@Slf4j
@Component
@AllArgsConstructor
public class StoryboardProcessor {

    private final FileService fileService;
    private final AttachmentMapper attachmentMapper;

    /**
     * 处理分镜列表，返回包含时间轴与拼接结果的处理产物。
     *
     * @param clips             原始分镜列表
     * @param targetDurationMs  目标总时长（毫秒）
     * @param workingDir        工作目录
     * @return StoryboardResult 处理结果
     */
    public StoryboardResult process(List<StoryboardClip> clips, long targetDurationMs, Path workingDir)
            throws IOException, InterruptedException {
        if (targetDurationMs <= 0) {
            throw new IllegalArgumentException("目标时长必须大于0");
        }

        List<TimelineSegment> timeline = buildTimeline(clips, targetDurationMs);
        if (timeline.isEmpty()) {
            // 兜底：若没有任何片段，则补一段全空白
            timeline = List.of(TimelineSegment.builder()
                    .category(TimelineSegment.SegmentCategory.BLANK)
                    .startTime(0)
                    .endTime(targetDurationMs)
                    .build());
        }

        List<Path> tempFiles = new ArrayList<>();
        List<PreparedSegment> preparedSegments = materializeSegments(timeline, workingDir, tempFiles);
        Path mergedVideo = concatSegments(preparedSegments, workingDir, tempFiles);

        return StoryboardResult.builder()
                .timelineSegments(timeline)
                .preparedSegments(preparedSegments)
                .mergedVideo(mergedVideo)
                .temporaryFiles(tempFiles)
                .build();
    }

    /**
     * 基于输入分镜构建完整时间轴（含空白片段）。
     */
    List<TimelineSegment> buildTimeline(List<StoryboardClip> clips, long targetDurationMs) {
        if (clips == null || clips.isEmpty()) {
            return new ArrayList<>();
        }

        List<StoryboardClip> sortedClips = clips.stream()
                .filter(Objects::nonNull)
                .filter(clip -> clip.getDuration() > 0)
                .map(this::clampNegativeTimes)
                .map(clip -> clampToDuration(clip, targetDurationMs))
                .filter(clip -> clip.getDuration() > 0)
                .sorted(Comparator
                        .comparingLong(StoryboardClip::getStartTime)
                        .thenComparingInt(StoryboardClip::getOrder))
                .collect(Collectors.toList());

        List<TimelineSegment> segments = new ArrayList<>();
        for (StoryboardClip clip : sortedClips) {
            TimelineSegment newSegment = TimelineSegment.builder()
                    .category(TimelineSegment.SegmentCategory.ORIGINAL)
                    .sourceClip(clip)
                    .startTime(clip.getStartTime())
                    .endTime(clip.getEndTime())
                    .build();
            insertSegment(segments, newSegment);
        }

        return fillBlankSegments(segments, targetDurationMs);
    }

    private StoryboardClip clampNegativeTimes(StoryboardClip clip) {
        long start = Math.max(0, clip.getStartTime());
        long end = Math.max(start, clip.getEndTime());
        return StoryboardClip.builder()
                .resourceId(clip.getResourceId())
                .mediaType(clip.getMediaType())
                .startTime(start)
                .endTime(end)
                .order(clip.getOrder())
                .build();
    }

    private StoryboardClip clampToDuration(StoryboardClip clip, long targetDurationMs) {
        long start = Math.min(clip.getStartTime(), targetDurationMs);
        long end = Math.min(clip.getEndTime(), targetDurationMs);
        return StoryboardClip.builder()
                .resourceId(clip.getResourceId())
                .mediaType(clip.getMediaType())
                .startTime(start)
                .endTime(Math.max(start, end))
                .order(clip.getOrder())
                .build();
    }

    private void insertSegment(List<TimelineSegment> segments, TimelineSegment newSegment) {
        if (newSegment.getDuration() <= 0) {
            return;
        }

        List<TimelineSegment> toRemove = new ArrayList<>();
        List<TimelineSegment> toAdd = new ArrayList<>();

        for (TimelineSegment existing : segments) {
            if (!isOverlap(existing, newSegment)) {
                continue;
            }

            toRemove.add(existing);

            // 前半段保留
            if (existing.getStartTime() < newSegment.getStartTime()) {
                toAdd.add(cloneWithRange(existing, existing.getStartTime(), newSegment.getStartTime()));
            }

            // 后半段保留
            if (existing.getEndTime() > newSegment.getEndTime()) {
                toAdd.add(cloneWithRange(existing, newSegment.getEndTime(), existing.getEndTime()));
            }
        }

        segments.removeAll(toRemove);
        segments.addAll(toAdd);
        segments.add(newSegment);
        segments.sort(Comparator.comparingLong(TimelineSegment::getStartTime)
                .thenComparingLong(TimelineSegment::getEndTime));
    }

    private boolean isOverlap(TimelineSegment a, TimelineSegment b) {
        return a.getStartTime() < b.getEndTime() && b.getStartTime() < a.getEndTime();
    }

    private TimelineSegment cloneWithRange(TimelineSegment original, long start, long end) {
        return TimelineSegment.builder()
                .category(original.getCategory())
                .sourceClip(original.getSourceClip())
                .startTime(start)
                .endTime(end)
                .build();
    }

    private List<TimelineSegment> fillBlankSegments(List<TimelineSegment> originalSegments, long targetDurationMs) {
        List<TimelineSegment> sorted = originalSegments.stream()
                .sorted(Comparator.comparingLong(TimelineSegment::getStartTime))
                .collect(Collectors.toList());

        List<TimelineSegment> result = new ArrayList<>();
        long cursor = 0;

        for (TimelineSegment segment : sorted) {
            if (segment.getDuration() <= 0) {
                continue;
            }

            long start = Math.max(cursor, segment.getStartTime());
            long end = Math.min(segment.getEndTime(), targetDurationMs);
            if (end <= start) {
                continue;
            }

            if (start > cursor) {
                result.add(createBlank(cursor, start));
            }

            result.add(cloneWithRange(segment, start, end));
            cursor = end;
            if (cursor >= targetDurationMs) {
                break;
            }
        }

        if (cursor < targetDurationMs) {
            result.add(createBlank(cursor, targetDurationMs));
        }

        return result.stream()
                .filter(seg -> seg.getDuration() > 0)
                .collect(Collectors.toList());
    }

    private TimelineSegment createBlank(long start, long end) {
        return TimelineSegment.builder()
                .category(TimelineSegment.SegmentCategory.BLANK)
                .startTime(start)
                .endTime(end)
                .build();
    }

    private List<PreparedSegment> materializeSegments(List<TimelineSegment> segments, Path workingDir, List<Path> tempFiles)
            throws IOException, InterruptedException {
        List<PreparedSegment> prepared = new ArrayList<>();
        Map<String, ResourceDescriptor> descriptorCache = new HashMap<>();

        for (TimelineSegment segment : segments) {
            long duration = segment.getDuration();
            if (duration <= 0) {
                continue;
            }

            Path mediaPath;
            if (segment.getCategory() == TimelineSegment.SegmentCategory.BLANK) {
                mediaPath = createBlankVideo(duration, workingDir);
                tempFiles.add(mediaPath);
            } else {
                StoryboardClip clip = segment.getSourceClip();
                if (clip == null) {
                    log.warn("原始片段缺少关联分镜，自动补空白: start={}, end={}", segment.getStartTime(), segment.getEndTime());
                    mediaPath = createBlankVideo(duration, workingDir);
                    tempFiles.add(mediaPath);
                } else {
                    ResourceDescriptor descriptor = descriptorCache.computeIfAbsent(clip.getResourceId(),
                            key -> downloadResource(clip, workingDir, tempFiles));
                    mediaPath = prepareOriginalSegment(descriptor, clip, duration, workingDir, tempFiles);
                }
            }

            prepared.add(PreparedSegment.builder()
                    .timelineSegment(segment)
                    .mediaFile(mediaPath)
                    .build());
        }

        return prepared;
    }

    private ResourceDescriptor downloadResource(StoryboardClip clip, Path workingDir, List<Path> tempFiles) {
        try {
            // 1. 根据 fileId 查询 attachment 表获取 file_url
            Long attachmentId = Long.parseLong(clip.getResourceId());
            log.debug("查询附件信息 - attachmentId: {}", attachmentId);

            AttachmentDO attachment = attachmentMapper.selectById(attachmentId);
            if (attachment == null) {
                log.error("附件不存在 - attachmentId: {}", attachmentId);
                throw new IllegalArgumentException("附件不存在: fileId=" + clip.getResourceId());
            }

            log.debug("附件查询成功 - id: {}, fileName: {}, fileUrl: {}, fileType: {}",
                    attachment.getId(), attachment.getFileName(), attachment.getFileUrl(), attachment.getFileType());

            if (attachment.getFileUrl() == null || attachment.getFileUrl().trim().isEmpty()) {
                log.error("附件的fileUrl为空 - attachmentId: {}, fileName: {}", attachmentId, attachment.getFileName());
                throw new IllegalArgumentException("附件的fileUrl为空: fileId=" + clip.getResourceId());
            }

            // 2. 使用 file_url 下载文件
            String fileUrl = attachment.getFileUrl();
            log.info("开始下载分镜文件 - attachmentId: {}, fileUrl: {}", attachmentId, fileUrl);
            byte[] fileBytes = fileService.downloadFile(fileUrl);

            if (fileBytes == null || fileBytes.length == 0) {
                log.error("下载分镜文件为空 - attachmentId: {}, fileUrl: {}", attachmentId, fileUrl);
                throw new IllegalStateException("下载分镜文件为空: fileId=" + clip.getResourceId());
            }

            log.info("分镜文件下载成功 - attachmentId: {}, size: {} bytes", attachmentId, fileBytes.length);

            Path sourceFile = Files.createTempFile(workingDir, "storyboard_source_", ".bin");
            Files.write(sourceFile, fileBytes);
            tempFiles.add(sourceFile);

            boolean actualVideo = detectIfVideo(sourceFile);
            return new ResourceDescriptor(sourceFile, actualVideo);

        } catch (NumberFormatException e) {
            log.error("文件ID格式错误 - resourceId: {}", clip.getResourceId(), e);
            throw new RuntimeException("文件ID格式错误: fileId=" + clip.getResourceId(), e);
        } catch (Exception e) {
            log.error("下载分镜文件失败 - resourceId: {}", clip.getResourceId(), e);
            throw new RuntimeException("下载分镜文件失败: fileId=" + clip.getResourceId(), e);
        }
    }

    private Path prepareOriginalSegment(ResourceDescriptor descriptor, StoryboardClip clip, long durationMs,
                                        Path workingDir, List<Path> tempFiles) throws IOException, InterruptedException {
        Path output = Files.createTempFile(workingDir, "storyboard_segment_", ".mp4");
        Files.deleteIfExists(output);
        tempFiles.add(output);

        if (descriptor.actualVideo) {
            normalizeVideo(descriptor.sourceFile, output, durationMs);
        } else {
            convertImageToVideo(descriptor.sourceFile, output, durationMs);
        }

        return output;
    }

    private Path createBlankVideo(long durationMs, Path workingDir) throws IOException, InterruptedException {
        double durationSec = durationMs / 1000.0;
        Path blankSegment = Files.createTempFile(workingDir, "blank_segment_", ".mp4");
        Files.deleteIfExists(blankSegment);

        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-f", "lavfi",
                "-i", "color=c=black:s=1080x1920:r=30",
                "-t", String.format("%.3f", durationSec),
                "-c:v", "libx264",
                "-pix_fmt", "yuv420p",
                blankSegment.toString()
        );

        FFmpegUtil.runCommand(cmd);
        return blankSegment;
    }

    private Path concatSegments(List<PreparedSegment> segments, Path workingDir, List<Path> tempFiles)
            throws IOException, InterruptedException {
        if (segments.isEmpty()) {
            throw new IllegalStateException("没有可拼接的分镜片段");
        }

        Path concatFile = Files.createTempFile(workingDir, "concat_storyboard_", ".txt");
        tempFiles.add(concatFile);

        List<String> lines = new ArrayList<>();
        for (PreparedSegment segment : segments) {
            lines.add("file '" + segment.getMediaFile().toAbsolutePath() + "'");
        }
        Files.write(concatFile, lines);

        Path outputVideo = workingDir.resolve("storyboard_track.mp4");
        Files.deleteIfExists(outputVideo);

        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-f", "concat",
                "-safe", "0",
                "-i", concatFile.toString(),
                "-c", "copy",
                outputVideo.toString()
        );
        FFmpegUtil.runCommand(cmd);

        return outputVideo;
    }

    private boolean detectIfVideo(Path filePath) {
        try {
            List<String> cmd = List.of(
                    "ffprobe", "-v", "error",
                    "-select_streams", "v:0",
                    "-show_entries", "stream=codec_name,codec_type,nb_frames",
                    "-of", "csv=p=0",
                    filePath.toString()
            );

            Process process = new ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .start();

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.warn("ffprobe 执行失败，默认按图片处理 - exitCode: {}", exitCode);
                return false;
            }

            String[] parts = output.toString().trim().split(",");
            if (parts.length >= 2) {
                String codecName = parts[0].trim();
                String codecType = parts[1].trim();
                String nbFrames = parts.length >= 3 ? parts[2].trim() : "N/A";

                if ("video".equalsIgnoreCase(codecType)) {
                    if (("mjpeg".equalsIgnoreCase(codecName) || "png".equalsIgnoreCase(codecName)
                            || "jpeg".equalsIgnoreCase(codecName))
                            && ("1".equals(nbFrames) || "N/A".equalsIgnoreCase(nbFrames))) {
                        return false;
                    }
                    return true;
                }
            }

        } catch (Exception e) {
            log.warn("检测文件类型失败，默认按图片处理: {}", e.getMessage());
        }
        return false;
    }

    private void normalizeVideo(Path inputVideo, Path outputVideo, long durationMs)
            throws IOException, InterruptedException {
        double targetDurationSec = durationMs / 1000.0;
        double actualDuration = FFmpegUtil.getVideoDuration(inputVideo.toString());

        if (Math.abs(actualDuration - targetDurationSec) < 0.05) {
            List<String> cmd = List.of(
                    "ffmpeg", "-y",
                    "-i", inputVideo.toString(),
                    "-vf", "scale=576:1024:force_original_aspect_ratio=decrease,pad=576:1024:(ow-iw)/2:(oh-ih)/2:black,fps=30",
                    "-c:v", "libx264",
                    "-pix_fmt", "yuv420p",
                    "-an",
                    outputVideo.toString()
            );
            FFmpegUtil.runCommand(cmd);
        } else if (actualDuration > targetDurationSec) {
            List<String> cmd = List.of(
                    "ffmpeg", "-y",
                    "-i", inputVideo.toString(),
                    "-t", String.format("%.3f", targetDurationSec),
                    "-vf", "scale=576:1024:force_original_aspect_ratio=decrease,pad=576:1024:(ow-iw)/2:(oh-ih)/2:black,fps=30",
                    "-c:v", "libx264",
                    "-pix_fmt", "yuv420p",
                    "-an",
                    outputVideo.toString()
            );
            FFmpegUtil.runCommand(cmd);
        } else {
            int loopTimes = (int) Math.ceil(targetDurationSec / Math.max(actualDuration, 0.1));
            List<String> cmd = List.of(
                    "ffmpeg", "-y",
                    "-stream_loop", String.valueOf(Math.max(0, loopTimes - 1)),
                    "-i", inputVideo.toString(),
                    "-t", String.format("%.3f", targetDurationSec),
                    "-vf", "scale=576:1024:force_original_aspect_ratio=decrease,pad=576:1024:(ow-iw)/2:(oh-ih)/2:black,fps=30",
                    "-c:v", "libx264",
                    "-pix_fmt", "yuv420p",
                    "-an",
                    outputVideo.toString()
            );
            FFmpegUtil.runCommand(cmd);
        }
    }

    private void convertImageToVideo(Path imagePath, Path outputVideo, long durationMs)
            throws IOException, InterruptedException {
        double durationSec = durationMs / 1000.0;
        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-loop", "1",
                "-i", imagePath.toString(),
                "-t", String.format("%.3f", durationSec),
                "-vf", "scale=576:1024:force_original_aspect_ratio=decrease,pad=576:1024:(ow-iw)/2:(oh-ih)/2:black,fps=30",
                "-c:v", "libx264",
                "-pix_fmt", "yuv420p",
                outputVideo.toString()
        );
        FFmpegUtil.runCommand(cmd);
    }

    @Data
    @AllArgsConstructor
    private static class ResourceDescriptor {
        private Path sourceFile;
        private boolean actualVideo;
    }

    @Data
    @Builder
    public static class PreparedSegment {
        private TimelineSegment timelineSegment;
        private Path mediaFile;
    }

    @Data
    @Builder
    public static class StoryboardResult {
        private List<TimelineSegment> timelineSegments;
        private List<PreparedSegment> preparedSegments;
        private Path mergedVideo;
        private List<Path> temporaryFiles;
    }
}
