package com.storycraft.util.video.processor;

import com.storycraft.domain.AttachmentDO;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.util.video.AudioMixerUtil;
import com.storycraft.util.video.model.AudioTrack;
import com.storycraft.util.video.model.VideoCompositionContext;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 音频轨道处理器
 * 负责处理和混合多个音频轨道（BGM + 配音）
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Component
@AllArgsConstructor
public class AudioTrackProcessor implements TrackProcessor<VideoCompositionContext> {

    private final FileService fileService;
    private final AttachmentMapper attachmentMapper;

    @Override
    public Path process(VideoCompositionContext context, Path workingDir) throws IOException, InterruptedException {
        if (!isValid(context)) {
            log.warn("音频轨道无效，跳过处理");
            return null;
        }

        log.info("开始处理音频轨道 - sceneId: {}, 音频数: {}, 视频时长: {}ms",
                context.getSceneId(), context.getAudioTracks().size(), context.getTotalDuration());

        List<Path> downloadedAudioFiles = new ArrayList<>();

        try {
            // 获取视频的实际时长（毫秒）作为BGM时长调整的约束
            long videoDuration = context.getTotalDuration() != null ? context.getTotalDuration() : 30000L;
            log.info("视频预期时长: {}ms ({}秒)", videoDuration, videoDuration / 1000.0);

            // 1. 下载所有音频文件
            List<AudioTrack> localAudioTracks = new ArrayList<>();
            for (AudioTrack track : context.getAudioTracks()) {
                Path audioFile = downloadAudioFile(track, workingDir);
                downloadedAudioFiles.add(audioFile);

                // 获取实际音频时长（毫秒）
                long actualDuration = (long) (com.storycraft.util.video.FFmpegUtil.getAudioDuration(audioFile.toString()) * 1000);
                log.info("获取音频时长 - type: {}, duration: {}ms", track.getTrackType(), actualDuration);

                // 创建指向本地文件的 AudioTrack
                AudioTrack localTrack = AudioTrack.builder()
                        .audioPath(audioFile.toString())
                        .startTime(track.getStartTime())
                        .endTime(track.getEndTime())
                        .volume(track.getVolume())
                        .fadeIn(track.getFadeIn())
                        .fadeOut(track.getFadeOut())
                        .loop(track.isLoop())
                        .trackType(track.getTrackType())
                        .actualDuration(actualDuration)  // 设置实际音频时长
                        .build();
                localAudioTracks.add(localTrack);
            }

            // 2. 混合音频轨道
            Path mixedAudio = workingDir.resolve("mixed_audio.mp3");
            if (localAudioTracks.size() == 1) {
                // 检查单轨道是否是BGM且需要时长调整
                AudioTrack singleTrack = localAudioTracks.get(0);
                if ("BGM".equals(singleTrack.getTrackType()) &&
                    com.storycraft.util.video.BgmAudioAdjustmentUtil.needsAdjustment(singleTrack, videoDuration)) {
                    // BGM需要时长调整，直接调用调整方法生成目标时长的文件
                    log.info("单个BGM轨道需要时长调整，直接生成目标时长文件");
                    Path adjustedAudio = adjustBgmDuration(singleTrack, videoDuration, workingDir);
                    Files.move(adjustedAudio, mixedAudio, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    log.info("BGM已调整为目标时长: {}ms", videoDuration);
                } else {
                    // 非BGM或无需调整，直接复制
                    Files.copy(downloadedAudioFiles.get(0), mixedAudio);
                    log.info("单音频轨道，直接使用: {}", mixedAudio);
                }
            } else {
                // 多轨道，需要混音
                mixAudioTracks(localAudioTracks, mixedAudio, videoDuration);
            }

            log.info("音频轨道处理完成: {}", mixedAudio);
            return mixedAudio;

        } finally {
            // 注意：不清理下载的音频文件，它们还需要用于最终合成
            // 清理工作由调用方负责
        }
    }

    @Override
    public boolean isValid(VideoCompositionContext context) {
        return context != null && context.hasAudioTracks();
    }

    /**
     * 下载音频文件
     */
    private Path downloadAudioFile(AudioTrack track, Path workingDir) throws IOException {
        log.info("下载音频文件 - fileId: {}, type: {}", track.getAudioPath(), track.getTrackType());

        // 检查必要字段
        if (track.getAudioPath() == null || track.getAudioPath().trim().isEmpty()) {
            throw new IllegalArgumentException("音频轨道缺少 audioPath: " + track);
        }

        try {
            // 1. 根据 fileId 查询 attachment 表获取 file_url
            Long attachmentId = Long.parseLong(track.getAudioPath());
            log.debug("查询音频附件信息 - attachmentId: {}", attachmentId);

            AttachmentDO attachment = attachmentMapper.selectById(attachmentId);
            if (attachment == null) {
                log.error("音频附件不存在 - attachmentId: {}", attachmentId);
                throw new IllegalArgumentException("音频附件不存在: fileId=" + track.getAudioPath());
            }

            log.debug("音频附件查询成功 - id: {}, fileName: {}, fileUrl: {}, fileType: {}",
                    attachment.getId(), attachment.getFileName(), attachment.getFileUrl(), attachment.getFileType());

            if (attachment.getFileUrl() == null || attachment.getFileUrl().trim().isEmpty()) {
                log.error("音频附件的fileUrl为空 - attachmentId: {}, fileName: {}", attachmentId, attachment.getFileName());
                throw new IllegalArgumentException("音频附件的fileUrl为空: fileId=" + track.getAudioPath());
            }

            // 2. 使用 file_url 下载文件
            String fileUrl = attachment.getFileUrl();
            log.info("开始下载音频文件 - attachmentId: {}, fileUrl: {}", attachmentId, fileUrl);
            byte[] fileContent = fileService.downloadFile(fileUrl);

            if (fileContent == null || fileContent.length == 0) {
                log.error("下载音频文件为空 - attachmentId: {}, fileUrl: {}", attachmentId, fileUrl);
                throw new IllegalStateException("下载的音频文件内容为空: fileId=" + track.getAudioPath());
            }

            log.info("音频文件下载成功 - attachmentId: {}, size: {} bytes", attachmentId, fileContent.length);

            Path audioFile = Files.createTempFile(workingDir, "audio_", ".mp3");
            Files.write(audioFile, fileContent);

            return audioFile;

        } catch (NumberFormatException e) {
            log.error("音频文件ID格式错误 - audioPath: {}", track.getAudioPath(), e);
            throw new IllegalArgumentException("音频文件ID格式错误: " + track.getAudioPath(), e);
        } catch (IOException e) {
            log.error("下载音频文件失败 - audioPath: {}", track.getAudioPath(), e);
            throw e;
        } catch (Exception e) {
            log.error("处理音频文件失败 - audioPath: {}", track.getAudioPath(), e);
            throw new RuntimeException("处理音频文件失败: fileId=" + track.getAudioPath(), e);
        }
    }

    /**
     * 混合多个音频轨道
     */
    private void mixAudioTracks(List<AudioTrack> audioTracks, Path output, long videoDuration)
            throws IOException, InterruptedException {
        log.info("混合 {} 个音频轨道，视频时长: {}ms", audioTracks.size(), videoDuration);

        // 创建临时视频（用于借助 AudioMixerUtil 混音）
        Path tempVideo = output.getParent().resolve("temp_blank_video.mp4");
        List<Path> adjustedAudioFiles = new ArrayList<>();  // 追踪调整后的BGM文件，用于清理

        try {
            // 1. 预处理BGM：将所有需要调整的BGM扩展到视频时长
            List<AudioTrack> processedTracks = new ArrayList<>();
            for (AudioTrack track : audioTracks) {
                if ("BGM".equals(track.getTrackType()) &&
                    com.storycraft.util.video.BgmAudioAdjustmentUtil.needsAdjustment(track, videoDuration)) {
                    // BGM需要时长调整，用FFmpeg重新编码为目标时长
                    Path adjustedAudio = adjustBgmDuration(track, videoDuration, output.getParent());
                    adjustedAudioFiles.add(adjustedAudio);  // 追踪调整后的文件

                    AudioTrack adjustedTrack = AudioTrack.builder()
                            .audioPath(adjustedAudio.toString())
                            .startTime(track.getStartTime())
                            .endTime(track.getEndTime())
                            .volume(track.getVolume())
                            .fadeIn(track.getFadeIn())
                            .fadeOut(track.getFadeOut())
                            .loop(track.isLoop())
                            .trackType(track.getTrackType())
                            .actualDuration(videoDuration)
                            .build();
                    processedTracks.add(adjustedTrack);
                    log.info("BGM已调整为视频时长: {}ms", videoDuration);
                } else {
                    processedTracks.add(track);
                }
            }

            // 2. 创建一个临时空白视频（时长基于视频时长）
            int videoDurationSec = (int) (videoDuration / 1000);
            createBlankVideo(tempVideo, videoDurationSec + 5);

            // 3. 使用 AudioMixerUtil 添加多音轨（此时不再需要时长调整，因为BGM已经是目标时长）
            Path videoWithAudio = output.getParent().resolve("video_with_audio.mp4");
            // 创建新的不需要时长调整的音轨
            List<AudioTrack> finalTracks = new ArrayList<>();
            for (AudioTrack track : processedTracks) {
                AudioTrack finalTrack = AudioTrack.builder()
                        .audioPath(track.getAudioPath())
                        .startTime(track.getStartTime())
                        .endTime(track.getEndTime())
                        .volume(track.getVolume())
                        .fadeIn(track.getFadeIn())
                        .fadeOut(track.getFadeOut())
                        .loop(track.isLoop())
                        .trackType(track.getTrackType())
                        .actualDuration(track.getActualDuration())
                        .build();
                finalTracks.add(finalTrack);
            }
            AudioMixerUtil.addMultipleAudio(tempVideo.toString(), finalTracks, videoWithAudio.toString(), videoDuration);

            // 4. 提取音频
            AudioMixerUtil.extractAudio(videoWithAudio.toString(), output.toString());

            // 清理临时文件
            Files.deleteIfExists(tempVideo);
            Files.deleteIfExists(videoWithAudio);
            for (Path adjustedAudio : adjustedAudioFiles) {
                Files.deleteIfExists(adjustedAudio);
            }

        } catch (Exception e) {
            log.error("音频混合失败", e);
            throw e;
        }
    }

    /**
     * 调整BGM时长：使用FFmpeg -stream_loop 和 -t 参数生成真实的目标时长音频文件
     * 这是最稳定和可靠的方法，通过重新编码生成真实的目标时长文件
     *
     * !!!重要!!!：使用BGM的有效播放时长（endTime - startTime），而不是整个视频时长
     * 例如：BGM设置为0-5秒，视频总时长60秒
     * 应该生成5秒的BGM，而不是60秒的BGM
     */
    private Path adjustBgmDuration(AudioTrack bgmTrack, long videoDuration, Path workingDir)
            throws IOException, InterruptedException {
        Path adjustedAudio = workingDir.resolve("bgm_adjusted_" + System.nanoTime() + ".mp3");

        // 计算BGM的有效时长（endTime - startTime）
        // 同时约束不超过视频总时长
        long bgmStartTime = bgmTrack.getStartTime() != null ? bgmTrack.getStartTime() : 0L;
        long bgmEndTime = bgmTrack.getEndTime() != null ? bgmTrack.getEndTime() : videoDuration;
        long effectiveEndTime = Math.min(bgmEndTime, videoDuration);
        long effectiveDuration = Math.max(effectiveEndTime - bgmStartTime, 1000);  // 最小1秒

        double durationSec = effectiveDuration / 1000.0;
        int loopCount = (int) Math.ceil(durationSec / (bgmTrack.getActualDuration() / 1000.0));

        // 使用 -stream_loop 在输入端循环音频，然后用 -t 限制输出到精确的目标时长
        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-stream_loop", String.valueOf(loopCount),
                "-i", bgmTrack.getAudioPath(),
                "-t", String.valueOf(durationSec),
                "-c:a", "libmp3lame",
                "-q:a", "2",
                adjustedAudio.toString()
        );

        log.info("生成BGM文件: BGM时间轴={}~{}ms, 有效时长={}ms (视频总时长={}ms), 循环次数={}, 输出文件={}",
                bgmStartTime, bgmEndTime, effectiveDuration, videoDuration, loopCount, adjustedAudio);

        com.storycraft.util.video.FFmpegUtil.runCommand(cmd);
        return adjustedAudio;
    }

    /**
     * 计算最大时长（秒）
     */
    private int calculateMaxDuration(List<AudioTrack> audioTracks) {
        int maxDuration = 30; // 默认30秒
        for (AudioTrack track : audioTracks) {
            if (track.getEndTime() != null) {
                // endTime 现在是毫秒，转换为秒
                int endTimeSec = (int) (track.getEndTime() / 1000);
                maxDuration = Math.max(maxDuration, endTimeSec);
            }
        }
        return maxDuration + 5; // 增加5秒缓冲
    }

    /**
     * 创建空白视频
     */
    private void createBlankVideo(Path output, int durationSec) throws IOException, InterruptedException {
        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-f", "lavfi",
                "-i", "color=c=black:s=1920x1080:r=30",
                "-f", "lavfi",
                "-i", "anullsrc=channel_layout=stereo:sample_rate=44100",
                "-t", String.valueOf(durationSec),
                "-c:v", "libx264",
                "-pix_fmt", "yuv420p",
                "-c:a", "aac",
                "-shortest",
                output.toString()
        );

        com.storycraft.util.video.FFmpegUtil.runCommand(cmd);
    }
}
