package com.storycraft.util.video.builder;

import com.storycraft.config.SubtitleConfig;
import com.storycraft.domain.BgmResourceDO;
import com.storycraft.domain.DubbingResourceDO;
import com.storycraft.domain.StoryboardDO;
import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.dto.SceneResourcesDTO;
import com.storycraft.util.video.model.AudioTrack;
import com.storycraft.util.video.model.SubtitleSegment;
import com.storycraft.util.video.model.SubtitleStyle;
import com.storycraft.util.video.model.VideoCompositionContext;
import com.storycraft.util.video.model.VideoSegment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 视频合成上下文构建器
 * 负责将场景资源转换为视频合成上下文
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Component
public class VideoCompositionContextBuilder {

    private static SubtitleConfig subtitleConfig;

    /**
     * Spring 注入 SubtitleConfig
     */
    @Autowired
    public void setSubtitleConfig(SubtitleConfig config) {
        VideoCompositionContextBuilder.subtitleConfig = config;
    }

    /**
     * 从场景资源构建合成上下文
     *
     * @param userId 用户ID
     * @param sceneId 场景ID
     * @param resources 场景资源
     * @return 视频合成上下文
     */
    public VideoCompositionContext buildFromResources(
            String userId,
            Long sceneId,
            SceneResourcesDTO resources) {

        log.info("开始构建视频合成上下文 - sceneId: {}", sceneId);

        // 1. 构建视频轨道（分镜）
        List<VideoSegment> videoSegments = buildVideoSegments(resources.getStoryboards());

        // 2. 构建配音轨道
        List<AudioTrack> dubbingTracks = buildDubbingTracks(resources.getDubbings());

        // 3. 构建字幕轨道（只包含对话字幕，用于渲染）
        List<SubtitleSegment> subtitleSegments = buildSubtitleSegments(resources.getSubtitles());

        // 4. 计算视频总时长（仅基于分镜、配音、字幕，不含BGM）
        Long totalDuration = calculateTotalDurationWithoutBGM(videoSegments, dubbingTracks, subtitleSegments);
        log.info("视频总时长（不含BGM）: {} ms ({} 秒)", totalDuration, totalDuration / 1000.0);

        // 5. 构建BGM轨道（基于计算好的totalDuration进行时间约束）
        List<AudioTrack> bgmTracks = buildBgmTracks(resources.getBgms(), resources.getSubtitles(), totalDuration);

        // 6. 合并所有音频轨道
        List<AudioTrack> audioTracks = new ArrayList<>();
        audioTracks.addAll(dubbingTracks);
        audioTracks.addAll(bgmTracks);

        log.info("=== 音频轨道构建结果 ===");
        log.info("配音轨道: {} 个", dubbingTracks.size());
        log.info("BGM轨道: {} 个", bgmTracks.size());
        log.info("音频轨道总数: {} 个", audioTracks.size());
        if (audioTracks.isEmpty()) {
            log.warn("!!! 警告：没有任何音频轨道，视频将没有声音 !!!");
        }
        log.info("======================");

        // 7. 从配置创建字幕样式
        SubtitleStyle subtitleStyle = createSubtitleStyleFromConfig();

        return VideoCompositionContext.builder()
                .userId(userId)
                .sceneId(sceneId)
                .videoSegments(videoSegments)
                .audioTracks(audioTracks)
                .subtitleSegments(subtitleSegments)
                .totalDuration(totalDuration)
                .subtitleStyle(subtitleStyle)
                .build();
    }

    /**
     * 从配置创建字幕样式
     */
    private SubtitleStyle createSubtitleStyleFromConfig() {
        log.info("=== 字幕配置检查 ===");
        log.info("subtitleConfig 对象: {}", subtitleConfig != null ? "已注入" : "null");
        if (subtitleConfig != null) {
            log.info("配置文件中的字幕样式 - fontSize: {}, maxCharsPerLine: {}, marginV: {}, format: {}, fontName: {}",
                    subtitleConfig.getFontSize(), subtitleConfig.getMaxCharsPerLine(),
                    subtitleConfig.getMarginV() != null ? subtitleConfig.getMarginV() : 0,
                    subtitleConfig.getFormat() != null ? subtitleConfig.getFormat() : "ass",
                    subtitleConfig.getFontName() != null ? subtitleConfig.getFontName() : "Heiti SC");

            SubtitleStyle style = SubtitleStyle.builder()
                    .fontSize(subtitleConfig.getFontSize())
                    .maxCharsPerLine(subtitleConfig.getMaxCharsPerLine())
                    .previewOffsetY(subtitleConfig.getMarginV() != null ? subtitleConfig.getMarginV() : 0)
                    .format(subtitleConfig.getFormat() != null ? subtitleConfig.getFormat() : "ass")
                    .fontName(subtitleConfig.getFontName() != null ? subtitleConfig.getFontName() : "Heiti SC")
                    .primaryColor(subtitleConfig.getPrimaryColor() != null ? subtitleConfig.getPrimaryColor() : "&HFFFFFF&")
                    .outlineColor(subtitleConfig.getOutlineColor() != null ? subtitleConfig.getOutlineColor() : "&H000000&")
                    .outline(subtitleConfig.getOutline())
                    .shadow(subtitleConfig.getShadow())
                    .build();

            log.info("创建的 SubtitleStyle - fontSize: {}, maxCharsPerLine: {}, previewOffsetY: {}, format: {}, fontName: {}",
                    style.getFontSize(), style.getMaxCharsPerLine(), style.getPreviewOffsetY(),
                    style.getFormat(), style.getFontName());
            log.info("===================");
            return style;
        } else {
            log.warn("字幕配置未加载，使用默认样式");
            log.info("===================");
            return SubtitleStyle.defaultStyle();
        }
    }

    /**
     * 构建视频片段列表
     */
    private List<VideoSegment> buildVideoSegments(List<StoryboardDO> storyboards) {
        List<VideoSegment> segments = new ArrayList<>();

        if (storyboards == null || storyboards.isEmpty()) {
            log.warn("没有分镜数据");
            return segments;
        }

        for (StoryboardDO storyboard : storyboards) {
            // 检查必要字段
            if (storyboard.getFileId() == null) {
                log.warn("分镜缺少 fileId，跳过: storyboardId={}, order={}",
                        storyboard.getId(), storyboard.getStoryboardOrder());
                continue;
            }

            if (storyboard.getStartTime() == null || storyboard.getEndTime() == null) {
                log.warn("分镜缺少时间信息，跳过: storyboardId={}, fileId={}",
                        storyboard.getId(), storyboard.getFileId());
                continue;
            }

            // 根据 generateType 判断类型：1-图片，2-视频
            VideoSegment.SegmentType type = (storyboard.getGenerateType() != null && storyboard.getGenerateType() == 2)
                    ? VideoSegment.SegmentType.VIDEO
                    : VideoSegment.SegmentType.IMAGE;

            VideoSegment segment = VideoSegment.builder()
                    .type(type)
                    .fileId(storyboard.getFileId())
                    .startTime(storyboard.getStartTime())
                    .endTime(storyboard.getEndTime())
                    .build();

            segments.add(segment);
        }

        log.info("构建视频片段: {} 个（跳过 {} 个无效分镜）", segments.size(),
                storyboards.size() - segments.size());
        return segments;
    }

    /**
     * 构建配音轨道列表
     */
    private List<AudioTrack> buildDubbingTracks(List<DubbingResourceDO> dubbings) {
        List<AudioTrack> tracks = new ArrayList<>();

        if (dubbings == null || dubbings.isEmpty()) {
            log.info("没有配音资源");
            return tracks;
        }

        int skippedCount = 0;
        for (DubbingResourceDO dubbing : dubbings) {
            if (dubbing.getFileId() == null || dubbing.getFileId().trim().isEmpty()) {
                log.warn("配音资源缺少 fileId，跳过: id={}", dubbing.getId());
                skippedCount++;
                continue;
            }

            if (dubbing.getStartTime() == null || dubbing.getEndTime() == null) {
                log.warn("配音资源缺少时间信息，跳过: id={}, fileId={}",
                        dubbing.getId(), dubbing.getFileId());
                skippedCount++;
                continue;
            }

            AudioTrack track = AudioTrack.builder()
                    .audioPath(dubbing.getFileId())  // 存储 fileId
                    .startTime(dubbing.getStartTime())
                    .endTime(dubbing.getEndTime())
                    .volume(dubbing.getVolume() != null ? dubbing.getVolume() : 1.0)
                    .fadeIn(0.0)
                    .fadeOut(0.0)
                    .loop(false)
                    .trackType("DIALOGUE")
                    .build();

            tracks.add(track);
            log.debug("添加配音轨道 - id: {}, fileId: {}, start: {}ms, end: {}ms",
                    dubbing.getId(), dubbing.getFileId(), dubbing.getStartTime(), dubbing.getEndTime());
        }

        log.info("构建配音轨道: {} 个（跳过 {} 个无效资源）", tracks.size(), skippedCount);
        return tracks;
    }

    /**
     * 构建BGM轨道列表
     * 从 subtitle_content 表（scriptType=3）获取BGM的时间轴信息
     *
     * 重要：BGM的有效播放时间 = BGM数据库时间轴 ∩ 视频时间轴
     * 例如：BGM设置5-10秒，视频总时长5秒，则BGM实际播放5秒
     *
     * @param bgms 背景音乐资源列表
     * @param subtitles 字幕内容列表（包含BGM时间轴信息）
     * @param videoDuration 视频总时长（毫秒）
     */
    private List<AudioTrack> buildBgmTracks(List<BgmResourceDO> bgms, List<SubtitleContentDO> subtitles, Long videoDuration) {
        List<AudioTrack> tracks = new ArrayList<>();

        if (bgms == null || bgms.isEmpty()) {
            log.info("没有BGM资源");
            return tracks;
        }

        int skippedCount = 0;

        for (BgmResourceDO bgm : bgms) {
            // 检查状态：只处理已生成的资源（status=1）
            if (bgm.getStatus() == null || bgm.getStatus() != 1) {
                log.warn("BGM资源状态不是已生成，跳过: id={}, status={}", bgm.getId(), bgm.getStatus());
                skippedCount++;
                continue;
            }

            if (bgm.getFileId() == null || bgm.getFileId().trim().isEmpty()) {
                log.warn("BGM资源缺少 fileId，跳过: id={}, audioName={}",
                        bgm.getId(), bgm.getAudioName());
                skippedCount++;
                continue;
            }

            // 从 subtitle_content 表（scriptType=3）查找对应BGM的时间轴信息
            SubtitleContentDO bgmSubtitle = findBgmSubtitle(subtitles, bgm.getFileId());
            if (bgmSubtitle == null || bgmSubtitle.getStartTime() == null || bgmSubtitle.getEndTime() == null) {
                log.warn("未找到BGM在subtitle_content表中的时间轴信息，跳过: bgmId={}, fileId={}, audioName={}",
                        bgm.getId(), bgm.getFileId(), bgm.getAudioName());
                skippedCount++;
                continue;
            }

            // !!!重要!!!：计算BGM的有效时间（BGM时间轴 ∩ 视频时间轴）
            Long bgmStartTime = bgmSubtitle.getStartTime();  // 数据库中的开始时间
            Long bgmEndTime = bgmSubtitle.getEndTime();      // 数据库中的结束时间

            // 应用交集逻辑
            Long effectiveStartTime = Math.max(bgmStartTime, 0L);
            Long effectiveEndTime = Math.min(bgmEndTime, videoDuration);

            // 如果交集为空（BGM完全在视频时间外），跳过
            if (effectiveEndTime <= effectiveStartTime) {
                log.warn("BGM时间完全在视频范围外，跳过: bgmId={}, fileId={}, BGM时间={}~{}ms, 视频时长={}ms",
                        bgm.getId(), bgm.getFileId(), bgmStartTime, bgmEndTime, videoDuration);
                skippedCount++;
                continue;
            }

            // BGM音量降低到原来的50%
            double originalVolume = bgm.getVolume() != null ? bgm.getVolume() : 0.3;
            double adjustedVolume = originalVolume * 0.5;  // 降低到50%

            AudioTrack track = AudioTrack.builder()
                    .audioPath(bgm.getFileId())  // 存储 fileId
                    .startTime(effectiveStartTime)   // 使用有效的开始时间
                    .endTime(effectiveEndTime)       // 使用有效的结束时间
                    .volume(adjustedVolume)  // 音量降低到原来的50%
                    .fadeIn(bgm.getFadeIn() != null ? bgm.getFadeIn() / 1000.0 : 0.0)
                    .fadeOut(bgm.getFadeOut() != null ? bgm.getFadeOut() / 1000.0 : 0.0)
                    .loop(bgm.getLoopEnabled() != null && bgm.getLoopEnabled() == 1)
                    .trackType("BGM")
                    .build();

            tracks.add(track);
            log.info("添加BGM轨道 - id: {}, fileId: {}, audioName: {}, 原始时间: {}~{}ms, 有效时间: {}~{}ms (视频时长: {}ms), volume: {}",
                    bgm.getId(), bgm.getFileId(), bgm.getAudioName(),
                    bgmStartTime, bgmEndTime, effectiveStartTime, effectiveEndTime, videoDuration, track.getVolume());
        }

        log.info("构建BGM轨道: {} 个（跳过 {} 个无效资源）", tracks.size(), skippedCount);
        return tracks;
    }

    /**
     * 从 subtitle_content 表中查找 BGM 对应的时间轴信息
     * 查找 scriptType=3 且 fileId 匹配的记录
     */
    private SubtitleContentDO findBgmSubtitle(List<SubtitleContentDO> subtitles, String bgmFileId) {
        if (subtitles == null || subtitles.isEmpty() || bgmFileId == null) {
            return null;
        }

        for (SubtitleContentDO subtitle : subtitles) {
            // 查找 scriptType=3（背景音乐）且 fileId 匹配的记录
            if (subtitle.getScriptType() != null && subtitle.getScriptType() == 3
                    && bgmFileId.equals(subtitle.getFileId())) {
                log.debug("找到BGM时间轴 - subtitleId: {}, fileId: {}, start: {}ms, end: {}ms",
                        subtitle.getId(), bgmFileId, subtitle.getStartTime(), subtitle.getEndTime());
                return subtitle;
            }
        }

        log.debug("未找到BGM时间轴 - fileId: {}", bgmFileId);
        return null;
    }

    /**
     * 构建字幕片段列表
     * 注意：只筛选 scriptType=2 (对话) 的记录生成字幕文件
     * scriptType=1 (场景语言) 和 scriptType=3 (背景音乐) 不生成字幕
     */
    private List<SubtitleSegment> buildSubtitleSegments(List<SubtitleContentDO> subtitles) {
        List<SubtitleSegment> segments = new ArrayList<>();

        if (subtitles == null || subtitles.isEmpty()) {
            log.info("没有字幕数据");
            return segments;
        }

        int skippedCount = 0;
        for (SubtitleContentDO subtitle : subtitles) {
            // 只处理 scriptType=2 (对话) 的字幕
            if (subtitle.getScriptType() == null || subtitle.getScriptType() != 2) {
                log.debug("字幕类型不是对话(scriptType=2)，跳过: id={}, scriptType={}",
                        subtitle.getId(), subtitle.getScriptType());
                skippedCount++;
                continue;
            }

            // 检查必要字段
            if (subtitle.getStartTime() == null || subtitle.getEndTime() == null) {
                log.warn("字幕缺少时间信息，跳过: id={}", subtitle.getId());
                skippedCount++;
                continue;
            }

            if (subtitle.getContent() == null || subtitle.getContent().trim().isEmpty()) {
                log.warn("字幕内容为空，跳过: id={}", subtitle.getId());
                skippedCount++;
                continue;
            }

            SubtitleSegment segment = SubtitleSegment.builder()
                    .startTime(subtitle.getStartTime())
                    .endTime(subtitle.getEndTime())
                    .content(subtitle.getContent())
                    .scriptType(subtitle.getScriptType())
                    .build();

            segments.add(segment);
        }

        log.info("构建字幕片段: {} 个对话字幕（跳过 {} 个非对话或无效字幕）", segments.size(), skippedCount);
        return segments;
    }

    /**
     * 计算视频总时长（不含BGM）
     *
     * !!!重要规则!!!
     * 视频长度 = MAX(分镜最大时长, 配音最大时长, 字幕最大时长)
     * 三者取最大值，确保视频能容纳所有内容
     * BGM 不参与时长计算，BGM的有效播放时间由视频时长来约束
     *
     * @param videoSegments 视频片段（分镜）
     * @param dubbingTracks 配音轨道
     * @param subtitleSegments 字幕片段
     * @return 视频总时长（毫秒）
     */
    private Long calculateTotalDurationWithoutBGM(List<VideoSegment> videoSegments,
                                                   List<AudioTrack> dubbingTracks,
                                                   List<SubtitleSegment> subtitleSegments) {
        long maxDuration = 0L;

        // 1. 从分镜计算最大时长
        long videoMaxTime = 0L;
        for (VideoSegment segment : videoSegments) {
            if (segment.getEndTime() != null) {
                videoMaxTime = Math.max(videoMaxTime, segment.getEndTime());
            }
        }

        // 2. 从配音轨道计算最大时长（只计配音，不含BGM）
        long dubbingMaxTime = 0L;
        for (AudioTrack track : dubbingTracks) {
            if (track.getEndTime() != null && "DIALOGUE".equals(track.getTrackType())) {
                dubbingMaxTime = Math.max(dubbingMaxTime, track.getEndTime());
            }
        }

        // 3. 从对话字幕计算最大时长（不包含场景语言）
        long subtitleMaxTime = 0L;
        for (SubtitleSegment subtitle : subtitleSegments) {
            if (subtitle.getEndTime() != null) {
                subtitleMaxTime = Math.max(subtitleMaxTime, subtitle.getEndTime());
            }
        }

        // 4. 取三者的最大值
        maxDuration = Math.max(videoMaxTime, Math.max(dubbingMaxTime, subtitleMaxTime));

        log.info("计算视频总时长（不含BGM）: {} ms ({} 秒) [分镜: {}ms, 配音: {}ms, 对话字幕: {}ms]",
                maxDuration, maxDuration / 1000.0, videoMaxTime, dubbingMaxTime, subtitleMaxTime);
        return maxDuration;
    }

}
