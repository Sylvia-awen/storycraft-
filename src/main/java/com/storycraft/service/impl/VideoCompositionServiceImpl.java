package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.domain.QuestionDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.domain.StoryboardDO;
import com.storycraft.dto.SceneResourcesDTO;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.mapper.StoryboardMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.service.QuestionService;
import com.storycraft.service.SceneService;
import com.storycraft.service.VideoCompositionService;
import com.storycraft.util.image.ImageTextRenderer;
import com.storycraft.util.video.builder.VideoCompositionContextBuilder;
import com.storycraft.util.video.model.VideoCompositionContext;
import com.storycraft.util.video.model.VideoSegment;
import com.storycraft.util.video.pipeline.AudioComposer;
import com.storycraft.util.video.pipeline.StoryboardClip;
import com.storycraft.util.video.pipeline.StoryboardProcessor;
import com.storycraft.util.video.pipeline.SubtitleRenderer;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 视频合成服务实现
 * 负责协调各个轨道处理器，完成视频的最终合成
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Service
@AllArgsConstructor
public class VideoCompositionServiceImpl implements VideoCompositionService {

    private final SceneService sceneService;
    private final SceneRepository sceneRepository;
    private final StoryboardProcessor storyboardProcessor;
    private final SubtitleRenderer subtitleRenderer;
    private final AudioComposer audioComposer;
    private final FileService fileService;
    private final com.storycraft.common.FileUrlGenerator fileUrlGenerator;
    private final VideoCompositionContextBuilder contextBuilder;
    private final StoryboardMapper storyboardMapper;
    private final com.storycraft.mapper.AttachmentMapper attachmentMapper;
    private final QuestionService questionService;

    @Override
    public String composeSceneVideo(Long sceneId) throws Exception {
        log.info("开始合成场景视频 - sceneId: {}", sceneId);

        // 1. 查询场景信息和资源
        SceneDO scene = sceneRepository.getById(sceneId);
        if (scene == null) {
            throw new IllegalArgumentException("场景不存在: " + sceneId);
        }

        SceneResourcesDTO resources = sceneService.getSceneResources(sceneId);
        log.info("场景资源统计 - 分镜: {}, 音频: {}, 字幕: {}",
                resources.getStoryboards().size(),
                resources.getDubbings().size() + resources.getBgms().size(),
                resources.getSubtitles().size());

        // 打印所有分镜的详细信息
        if (resources.getStoryboards() != null && !resources.getStoryboards().isEmpty()) {
            log.info("=== 分镜详细信息 ===");
            for (int i = 0; i < resources.getStoryboards().size(); i++) {
                var storyboard = resources.getStoryboards().get(i);
                log.info("分镜[{}] - id: {}, fileId: {}, generateType: {}, startTime: {}, endTime: {}, duration: {}ms",
                        i, storyboard.getId(), storyboard.getFileId(), storyboard.getGenerateType(),
                        storyboard.getStartTime(), storyboard.getEndTime(),
                        (storyboard.getEndTime() != null && storyboard.getStartTime() != null)
                                ? (storyboard.getEndTime() - storyboard.getStartTime()) : "null");
            }
            log.info("===================");
        } else {
            log.warn("!!! 场景没有任何分镜数据 !!!");
        }

        // 2. 构建合成上下文
        VideoCompositionContext context = contextBuilder.buildFromResources(
                scene.getUserId(),
                sceneId,
                resources
        );

        // 3. 创建工作目录
        Path workingDir = Files.createTempDirectory("video_composition_" + sceneId + "_");
        List<Path> tempFiles = new ArrayList<>();

        try {
            long targetDuration = resolveTargetDuration(context);
            log.info("=== 视频合成时长分析 ===");
            log.info("context.getTotalDuration: {} ms ({} 秒)",
                    context.getTotalDuration(),
                    context.getTotalDuration() != null ? context.getTotalDuration() / 1000.0 : "null");
            log.info("分镜处理目标时长 - {} ms ({} 秒)", targetDuration, targetDuration / 1000.0);

            // 打印各轨道的最大时长
            if (context.hasVideoSegments()) {
                long maxVideoTime = context.getVideoSegments().stream()
                        .mapToLong(seg -> seg.getEndTime() != null ? seg.getEndTime() : 0L)
                        .max().orElse(0L);
                log.info("视频轨道最大时长: {} ms ({} 秒)", maxVideoTime, maxVideoTime / 1000.0);
            }
            if (context.hasAudioTracks()) {
                long maxAudioTime = context.getAudioTracks().stream()
                        .mapToLong(track -> track.getEndTime() != null ? track.getEndTime() : 0L)
                        .max().orElse(0L);
                log.info("音频轨道最大时长: {} ms ({} 秒)", maxAudioTime, maxAudioTime / 1000.0);
            }
            if (context.hasSubtitleSegments()) {
                long maxSubtitleTime = context.getSubtitleSegments().stream()
                        .mapToLong(sub -> sub.getEndTime() != null ? sub.getEndTime() : 0L)
                        .max().orElse(0L);
                log.info("字幕轨道最大时长: {} ms ({} 秒)", maxSubtitleTime, maxSubtitleTime / 1000.0);
            }
            log.info("======================");

            List<StoryboardClip> storyboardClips = buildStoryboardClips(context.getVideoSegments());
            log.info("=== 分镜片段处理结果 ===");
            log.info("从 context.getVideoSegments() 获得 {} 个视频片段",
                    context.getVideoSegments() != null ? context.getVideoSegments().size() : 0);
            log.info("构建出 {} 个有效的 StoryboardClip", storyboardClips.size());
            if (storyboardClips.isEmpty()) {
                log.error("!!! 警告：没有有效的分镜片段，将生成空白视频 !!!");
                log.error("请检查分镜数据的 fileId、startTime、endTime 字段是否完整且有效");
            }
            log.info("======================");

            StoryboardProcessor.StoryboardResult storyboardResult = storyboardProcessor.process(
                    storyboardClips,
                    targetDuration,
                    workingDir
            );
            tempFiles.addAll(storyboardResult.getTemporaryFiles());

            Path currentVideo = storyboardResult.getMergedVideo();
            log.info("分镜处理完成，得到视频轨道: {}", currentVideo);

            // 检测生成的视频实际时长
            try {
                double actualVideoDuration = com.storycraft.util.video.FFmpegUtil.getVideoDuration(currentVideo.toString());
                log.info("生成的视频实际时长: {} 秒 ({} ms)", actualVideoDuration, (long)(actualVideoDuration * 1000));
            } catch (Exception e) {
                log.warn("无法检测视频时长: {}", e.getMessage());
            }

            var subtitleResult = subtitleRenderer.render(context, currentVideo, workingDir);
            tempFiles.addAll(subtitleResult.getTemporaryFiles());
            if (subtitleResult.getVideoWithSubtitle() != null && !subtitleResult.getVideoWithSubtitle().equals(currentVideo)) {
                tempFiles.add(currentVideo);
                currentVideo = subtitleResult.getVideoWithSubtitle();
                log.info("字幕渲染完成，新视频: {}", currentVideo);
            } else {
                log.info("无字幕或无需额外处理，沿用原视频");
            }

            var audioResult = audioComposer.compose(context, currentVideo, workingDir);
            tempFiles.addAll(audioResult.getTemporaryFiles());
            if (audioResult.getVideoWithAudio() != null && !audioResult.getVideoWithAudio().equals(currentVideo)) {
                tempFiles.add(currentVideo);
                currentVideo = audioResult.getVideoWithAudio();
                log.info("音频合成完成，新视频: {}", currentVideo);
            } else {
                log.info("无音频或无需额外处理，沿用原视频");
            }
            final var ttt= currentVideo;
            tempFiles.removeIf(path -> path == null || path.equals(ttt));

            // 7. 处理特殊分镜（generateType=3），拼接到视频最后
            currentVideo = appendSpecialStoryboards(sceneId, scene.getUserId(), currentVideo, workingDir, tempFiles);

            Path finalVideo = currentVideo;

            // 8. 删除场景旧视频文件（如果存在）
            String oldFileId = scene.getFileId();
            if (oldFileId != null && !oldFileId.trim().isEmpty()) {
                try {
                    log.info("删除场景旧视频文件 - oldFileId: {}", oldFileId);
                    fileService.deleteFile(oldFileId);
                } catch (Exception e) {
                    log.warn("删除场景旧视频文件失败 - oldFileId: {}", oldFileId, e);
                    // 继续执行，不影响新视频上传
                }
            }

            // 9. 上传最终视频并获取文件ID
            String videoFileId = uploadFinalVideo(scene.getUserId(), finalVideo);
            log.info("最终视频上传成功 - fileId: {}", videoFileId);

            // 10. 更新场景的视频文件ID
            scene.setFileId(videoFileId);
            scene.setUpdateTime(LocalDateTime.now());
            sceneRepository.save(scene);
            log.info("场景视频文件ID已更新 - sceneId: {}, fileId: {}", sceneId, videoFileId);

            // 11. 生成下载地址
            String downloadUrl = fileUrlGenerator.generateDownloadUrl(videoFileId);

            log.info("场景视频合成完成 - sceneId: {}, fileId: {}, downloadUrl: {}", sceneId, videoFileId, downloadUrl);
            return downloadUrl;

        } finally {
            // 12. 清理临时文件
            cleanupTempFiles(workingDir, tempFiles);
        }
    }

    private long resolveTargetDuration(VideoCompositionContext context) {
        if (context == null) {
            return 60000L;
        }

        boolean hasMaterial = context.hasVideoSegments()
                || context.hasAudioTracks()
                || context.hasSubtitleSegments();
        if (!hasMaterial) {
            return 60000L;
        }

        Long total = context.getTotalDuration();
        if (total != null && total > 0) {
            return total;
        }

        return 5000L;
    }

    private List<StoryboardClip> buildStoryboardClips(List<VideoSegment> segments) {
        List<StoryboardClip> clips = new ArrayList<>();
        if (segments == null || segments.isEmpty()) {
            return clips;
        }

        for (int i = 0; i < segments.size(); i++) {
            VideoSegment segment = segments.get(i);
            if (segment == null) {
                continue;
            }

            if (segment.getFileId() == null || segment.getStartTime() == null || segment.getEndTime() == null) {
                log.warn("分镜缺少必要信息，跳过: fileId={}, start={}, end={}",
                        segment.getFileId(), segment.getStartTime(), segment.getEndTime());
                continue;
            }

            long duration = segment.getDuration() != null ? segment.getDuration()
                    : segment.getEndTime() - segment.getStartTime();
            if (duration <= 0) {
                log.warn("分镜时长无效，跳过: fileId={}, duration={}ms", segment.getFileId(), duration);
                continue;
            }

            StoryboardClip.MediaType mediaType = segment.getType() == VideoSegment.SegmentType.VIDEO
                    ? StoryboardClip.MediaType.VIDEO
                    : StoryboardClip.MediaType.IMAGE;

            clips.add(StoryboardClip.builder()
                    .resourceId(segment.getFileId())
                    .mediaType(mediaType)
                    .startTime(segment.getStartTime())
                    .endTime(segment.getEndTime())
                    .order(i)
                    .build());
        }

        log.info("构建有效分镜片段 {} 个", clips.size());
        return clips;
    }

    /**
     * 上传最终视频
     */
    private String uploadFinalVideo(String userId, Path videoPath) throws Exception {
        log.info("上传最终视频 - size: {} bytes", Files.size(videoPath));

        byte[] videoContent = Files.readAllBytes(videoPath);
        String fileId = fileService.uploadFile(userId, videoContent, com.storycraft.common.AttachmentType.FILE_TYPE_VIDEO);

        log.info("视频上传成功 - fileId: {}", fileId);
        return fileId;
    }

    /**
     * 清理临时文件
     */
    private void cleanupTempFiles(Path workingDir, List<Path> tempFiles) {
        log.info("清理临时文件...");

        // 删除所有临时文件
        for (Path file : tempFiles) {
            try {
                Files.deleteIfExists(file);
            } catch (Exception e) {
                log.warn("删除临时文件失败: {}", file, e);
            }
        }

        // 递归删除工作目录及其所有内容
        try {
            deleteDirectoryRecursively(workingDir);
            log.info("工作目录清理完成: {}", workingDir);
        } catch (Exception e) {
            log.warn("删除工作目录失败: {}", workingDir, e);
        }
    }

    /**
     * 递归删除目录及其所有内容
     */
    private void deleteDirectoryRecursively(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }

        if (Files.isDirectory(directory)) {
            // 遍历目录中的所有文件和子目录
            try (var stream = Files.walk(directory)) {
                stream.sorted(java.util.Comparator.reverseOrder()) // 从深到浅排序，先删除子目录内容
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                                log.debug("已删除: {}", path);
                            } catch (IOException e) {
                                log.warn("删除文件失败: {}", path, e);
                            }
                        });
            }
        } else {
            Files.delete(directory);
        }
    }

    @Override
    public String composeEpisodeVideo(Long episodeId) throws Exception {
        log.info("开始合成剧集视频 - episodeId: {}", episodeId);

        // 1. 查询剧集下的所有场景（按 sceneOrder 排序）
        List<SceneDO> scenes = sceneRepository.listByEpisodeId(episodeId);
        if (scenes == null || scenes.isEmpty()) {
            throw new IllegalArgumentException("剧集下没有场景: " + episodeId);
        }
        log.info("找到 {} 个场景，准备合并所有场景资源生成完整视频", scenes.size());

        // 2. 合并所有场景的资源（因为时间轴是连续的）
        log.info("=== 开始合并所有场景资源 ===");
        SceneResourcesDTO mergedResources = new SceneResourcesDTO();
        mergedResources.setStoryboards(new ArrayList<>());
        mergedResources.setDubbings(new ArrayList<>());
        mergedResources.setBgms(new ArrayList<>());
        mergedResources.setSubtitles(new ArrayList<>());

        for (int i = 0; i < scenes.size(); i++) {
            SceneDO scene = scenes.get(i);
            log.info("合并场景 [{}/{}] - sceneId: {}, sceneTitle: {}",
                    i + 1, scenes.size(), scene.getId(), scene.getSceneTitle());

            SceneResourcesDTO sceneResources = sceneService.getSceneResources(scene.getId());
            mergedResources.getStoryboards().addAll(sceneResources.getStoryboards());
            mergedResources.getDubbings().addAll(sceneResources.getDubbings());
            mergedResources.getBgms().addAll(sceneResources.getBgms());
            mergedResources.getSubtitles().addAll(sceneResources.getSubtitles());

            log.info("场景资源统计 - 分镜: {}, 配音: {}, BGM: {}, 字幕: {}",
                    sceneResources.getStoryboards().size(),
                    sceneResources.getDubbings().size(),
                    sceneResources.getBgms().size(),
                    sceneResources.getSubtitles().size());
        }

        log.info("=== 资源合并完成 ===");
        log.info("总资源统计 - 分镜: {}, 配音: {}, BGM: {}, 字幕: {}",
                mergedResources.getStoryboards().size(),
                mergedResources.getDubbings().size(),
                mergedResources.getBgms().size(),
                mergedResources.getSubtitles().size());

        // 3. 使用合并后的资源生成完整视频
        String userId = scenes.get(0).getUserId();
        Long firstSceneId = scenes.get(0).getId();

        log.info("开始生成剧集完整视频（使用合并后的资源，时间轴连续）");

        // 创建工作目录
        Path workingDir = Files.createTempDirectory("episode_composition_" + episodeId + "_");
        List<Path> tempFiles = new ArrayList<>();

        try {
            // 构建合成上下文
            VideoCompositionContext context = contextBuilder.buildFromResources(
                    userId,
                    firstSceneId,  // 使用第一个场景ID作为标识
                    mergedResources
            );

            // 记录时长信息
            long videoMaxTime = 0L;
            if (context.hasVideoSegments()) {
                videoMaxTime = context.getVideoSegments().stream()
                        .mapToLong(seg -> seg.getEndTime() != null ? seg.getEndTime() : 0L)
                        .max().orElse(0L);
            }

            long audioMaxTime = 0L;
            if (context.hasAudioTracks()) {
                audioMaxTime = context.getAudioTracks().stream()
                        .filter(track -> !"BGM".equals(track.getTrackType()))
                        .mapToLong(track -> track.getEndTime() != null ? track.getEndTime() : 0L)
                        .max().orElse(0L);
            }

            long subtitleMaxTime = 0L;
            if (context.hasSubtitleSegments()) {
                subtitleMaxTime = context.getSubtitleSegments().stream()
                        .mapToLong(sub -> sub.getEndTime() != null ? sub.getEndTime() : 0L)
                        .max().orElse(0L);
            }

            Long finalDuration = context.getTotalDuration();

            log.info("=== 剧集视频时长分析 ===");
            log.info("分镜最大时长: {}ms ({}秒)", videoMaxTime, videoMaxTime / 1000.0);
            log.info("音频最大时长(不含BGM): {}ms ({}秒)", audioMaxTime, audioMaxTime / 1000.0);
            log.info("字幕最大时长(对话): {}ms ({}秒)", subtitleMaxTime, subtitleMaxTime / 1000.0);
            log.info("剧集最终时长: {}ms ({}秒) = MAX(分镜, 音频, 字幕)", finalDuration, finalDuration / 1000.0);
            log.info("========================");

            // 调用场景视频合成的核心逻辑（但传入合并后的资源）
            long targetDuration = resolveTargetDuration(context);

            List<StoryboardClip> storyboardClips = buildStoryboardClips(context.getVideoSegments());
            log.info("构建分镜片段 {} 个", storyboardClips.size());

            StoryboardProcessor.StoryboardResult storyboardResult = storyboardProcessor.process(
                    storyboardClips,
                    targetDuration,
                    workingDir
            );
            tempFiles.addAll(storyboardResult.getTemporaryFiles());

            Path currentVideo = storyboardResult.getMergedVideo();
            log.info("分镜处理完成，得到视频轨道: {}", currentVideo);

            // 字幕渲染
            var subtitleResult = subtitleRenderer.render(context, currentVideo, workingDir);
            tempFiles.addAll(subtitleResult.getTemporaryFiles());
            if (subtitleResult.getVideoWithSubtitle() != null && !subtitleResult.getVideoWithSubtitle().equals(currentVideo)) {
                tempFiles.add(currentVideo);
                currentVideo = subtitleResult.getVideoWithSubtitle();
                log.info("字幕渲染完成，新视频: {}", currentVideo);
            }

            // 音频合成
            var audioResult = audioComposer.compose(context, currentVideo, workingDir);
            tempFiles.addAll(audioResult.getTemporaryFiles());
            if (audioResult.getVideoWithAudio() != null && !audioResult.getVideoWithAudio().equals(currentVideo)) {
                tempFiles.add(currentVideo);
                currentVideo = audioResult.getVideoWithAudio();
                log.info("音频合成完成，新视频: {}", currentVideo);
            }

            final var ttt = currentVideo;
            tempFiles.removeIf(path -> path == null || path.equals(ttt));

            // 处理所有场景的问题，拼接到对应场景的视频后
            currentVideo = appendQuestionsForAllScenes(scenes, currentVideo, workingDir, tempFiles);

            Path finalVideo = currentVideo;

            // 上传最终视频
            String videoFileId = uploadFinalVideo(userId, finalVideo);
            log.info("剧集视频上传成功 - episodeId: {}, fileId: {}", episodeId, videoFileId);

            // 生成下载地址
            String downloadUrl = fileUrlGenerator.generateDownloadUrl(videoFileId);

            log.info("剧集视频合成完成 - episodeId: {}, fileId: {}, downloadUrl: {}",
                    episodeId, videoFileId, downloadUrl);
            return downloadUrl;

        } finally {
            // 清理临时文件
            cleanupTempFiles(workingDir, tempFiles);
        }
    }

    /**
     * 从下载URL中提取fileId
     */
    private String extractFileIdFromUrl(String downloadUrl) {
        // 支持参数名: fileId
        if (downloadUrl.contains("fileId=")) {
            String fileIdPart = downloadUrl.substring(downloadUrl.indexOf("fileId=") + 7);
            // 如果有&符号，截取到&之前
            int ampIndex = fileIdPart.indexOf("&");
            return ampIndex > 0 ? fileIdPart.substring(0, ampIndex) : fileIdPart;
        }

        throw new IllegalArgumentException("无法从URL中提取fileId: " + downloadUrl);
    }

    /**
     * 为剧集中所有场景处理问题
     * 从剧集的所有场景中查询问题，为有问题的场景生成问题画面并拼接
     *
     * @param scenes 场景列表
     * @param mainVideo 主视频路径
     * @param workingDir 工作目录
     * @param tempFiles 临时文件列表
     * @return 拼接后的视频路径
     */
    private Path appendQuestionsForAllScenes(List<SceneDO> scenes, Path mainVideo,
                                            Path workingDir, List<Path> tempFiles) throws Exception {
        if (scenes == null || scenes.isEmpty()) {
            log.info("场景列表为空，直接返回主视频");
            return mainVideo;
        }

        log.info("处理剧集中所有场景的问题 - 场景数: {}", scenes.size());

        // 为每个场景检查是否有问题
        List<String> videoPathsToConcat = new ArrayList<>();
        videoPathsToConcat.add(mainVideo.toString());

        for (int i = 0; i < scenes.size(); i++) {
            SceneDO scene = scenes.get(i);
            log.info("检查场景问题 [{}/{}] - sceneId: {}", i + 1, scenes.size(), scene.getId());

            QuestionDO question = questionService.getQuestionBySceneId(scene.getId());
            if (question == null) {
                log.info("场景没有问题 - sceneId: {}", scene.getId());
                continue;
            }

            log.info("找到问题 - sceneId: {}, questionId: {}, title: {}",
                    scene.getId(), question.getId(), question.getTitle());

            try {
                // 解析问题选项
                List<String> options = null;
                try {
                    options = new com.fasterxml.jackson.databind.ObjectMapper()
                            .readValue(question.getOptions(),
                                    new com.fasterxml.jackson.core.type.TypeReference<List<String>>(){});
                    log.info("问题选项解析成功 - 选项数: {}", options.size());
                } catch (Exception e) {
                    log.error("解析问题选项失败", e);
                    continue;
                }

                // 绘制问题画面
                byte[] questionImageBytes;
                try {
                    log.info("开始绘制问题画面 - 标题: {}", question.getTitle());
                    questionImageBytes = ImageTextRenderer.renderQuestionOnImage(null, question.getTitle(), options);
                    log.info("问题画面绘制成功 - size: {} bytes", questionImageBytes.length);
                } catch (Exception e) {
                    log.error("绘制问题画面失败", e);
                    continue;
                }

                // 保存问题画面（使用 PNG 格式）
                Path questionImagePath = workingDir.resolve("question_image_scene_" + scene.getId() + ".png");
                Files.write(questionImagePath, questionImageBytes);
                tempFiles.add(questionImagePath);
                log.info("问题画面保存成功 - path: {}", questionImagePath);

                // 生成1秒视频
                Path questionVideoPath = workingDir.resolve("question_video_scene_" + scene.getId() + ".mp4");
                try {
                    com.storycraft.util.video.FFmpegUtil.imageToVideoMatch(
                            questionImagePath.toString(),
                            mainVideo.toString(),
                            questionVideoPath.toString(),
                            1
                    );
                    tempFiles.add(questionVideoPath);
                    videoPathsToConcat.add(questionVideoPath.toString());
                    log.info("问题视频生成成功 - path: {}", questionVideoPath);
                } catch (Exception e) {
                    log.error("生成问题视频失败 - sceneId: {}", scene.getId(), e);
                }

            } catch (Exception e) {
                log.error("处理场景问题失败，跳过 - sceneId: {}", scene.getId(), e);
            }
        }

        // 如果有问题视频，拼接
        if (videoPathsToConcat.size() > 1) {
            log.info("开始拼接主视频和 {} 个问题视频", videoPathsToConcat.size() - 1);
            Path mergedVideoPath = workingDir.resolve("merged_with_questions.mp4");
            try {
                com.storycraft.util.video.FFmpegUtil.concatVideo(videoPathsToConcat, mergedVideoPath.toString());
                tempFiles.add(mergedVideoPath);
                log.info("视频拼接完成 - path: {}", mergedVideoPath);
                return mergedVideoPath;
            } catch (Exception e) {
                log.error("拼接视频失败", e);
                return mainVideo;
            }
        }

        log.info("没有问题需要处理，返回原主视频");
        return mainVideo;
    }

    /**
     * 处理问题数据，拼接到视频最后
     * 从问题表查询该场景的问题，动态生成问题画面，转换为1秒视频，拼接到主视频末尾
     *
     * @param sceneId 场景ID
     * @param userId 用户ID
     * @param mainVideo 主视频路径
     * @param workingDir 工作目录
     * @param tempFiles 临时文件列表
     * @return 拼接后的视频路径
     */
    private Path appendSpecialStoryboards(Long sceneId, String userId, Path mainVideo,
                                         Path workingDir, List<Path> tempFiles) throws Exception {
        log.info("检查场景是否有关联问题 - sceneId: {}", sceneId);

        // 1. 从问题表查询该场景的问题
        QuestionDO question = questionService.getQuestionBySceneId(sceneId);
        if (question == null) {
            log.info("场景没有关联问题，直接返回主视频 - sceneId: {}", sceneId);
            return mainVideo;
        }

        log.info("找到关联问题，开始处理 - sceneId: {}, questionId: {}, title: {}",
                sceneId, question.getId(), question.getTitle());

        try {
            // 2. 解析问题的选项列表（从JSON字符串转换为List）
            List<String> options = null;
            try {
                options = new com.fasterxml.jackson.databind.ObjectMapper()
                        .readValue(question.getOptions(),
                                new com.fasterxml.jackson.core.type.TypeReference<List<String>>(){});
                log.info("问题选项解析成功 - 选项数: {}", options.size());
            } catch (Exception e) {
                log.error("解析问题选项失败", e);
                throw new RuntimeException("解析问题选项失败: " + e.getMessage());
            }

            // 3. 绘制问题内容到图片
            byte[] questionImageBytes;
            try {
                log.info("开始绘制问题画面 - 标题: {}", question.getTitle());
                questionImageBytes = ImageTextRenderer.renderQuestionOnImage(
                        null,  // 不需要原始图片，renderQuestionOnImage可以生成新的
                        question.getTitle(),
                        options
                );
                log.info("问题画面绘制成功 - size: {} bytes", questionImageBytes.length);
            } catch (Exception e) {
                log.error("绘制问题画面失败", e);
                throw new RuntimeException("绘制问题画面失败: " + e.getMessage());
            }

            // 4. 保存问题画面为临时图片文件（使用 PNG 格式）
            Path questionImagePath = workingDir.resolve("question_image_" + sceneId + ".png");
            Files.write(questionImagePath, questionImageBytes);
            tempFiles.add(questionImagePath);
            log.info("问题画面保存成功 - path: {}", questionImagePath);

            // 5. 将问题图片转换为1秒视频（匹配主视频的分辨率和帧率）
            Path questionVideoPath = workingDir.resolve("question_video_" + sceneId + ".mp4");
            try {
                com.storycraft.util.video.FFmpegUtil.imageToVideoMatch(
                        questionImagePath.toString(),
                        mainVideo.toString(),  // 参考主视频的分辨率和帧率
                        questionVideoPath.toString(),
                        1  // 1秒时长
                );
                tempFiles.add(questionVideoPath);
                log.info("问题视频生成成功 - path: {}", questionVideoPath);
            } catch (Exception e) {
                log.error("生成问题视频失败", e);
                throw new RuntimeException("生成问题视频失败: " + e.getMessage());
            }

            // 6. 拼接主视频和问题视频
            List<String> videoPathsToConcat = new ArrayList<>();
            videoPathsToConcat.add(mainVideo.toString());
            videoPathsToConcat.add(questionVideoPath.toString());

            log.info("开始拼接主视频和问题视频");
            Path mergedVideoPath = workingDir.resolve("merged_with_question_" + sceneId + ".mp4");
            try {
                com.storycraft.util.video.FFmpegUtil.concatVideo(videoPathsToConcat, mergedVideoPath.toString());
                tempFiles.add(mergedVideoPath);
                log.info("视频拼接完成 - path: {}", mergedVideoPath);
                return mergedVideoPath;
            } catch (Exception e) {
                log.error("拼接视频失败", e);
                throw new RuntimeException("拼接视频失败: " + e.getMessage());
            }

        } catch (Exception e) {
            log.error("处理问题数据失败，返回原主视频 - sceneId: {}, error: {}",
                    sceneId, e.getMessage(), e);
            // 问题处理失败不影响整体流程，返回原主视频
            return mainVideo;
        }
    }
}
