package com.storycraft.web.controller;

import com.storycraft.common.AttachmentType;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.common.Result;
import com.storycraft.domain.SceneDO;
import com.storycraft.infrastructure.repository.SceneRepository;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.service.BgmResourceService;
import com.storycraft.service.MultimediaService;
import com.storycraft.service.VideoCompositionService;
import com.storycraft.util.video.FFmpegUtil;
import com.storycraft.web.dto.bgm.BgmResourceResp;
import com.storycraft.web.dto.bgm.QueryBgmListReq;
import com.storycraft.web.dto.file.PlayAudioReq;
import com.storycraft.web.dto.file.PlayAudioResp;
import com.storycraft.web.dto.video.VideoPreviewResp;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 多媒体控制器
 * 负责音频、视频等多媒体资源相关的接口
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@RestController
@RequestMapping()
@AllArgsConstructor
public class MultimediaController {

    private final MultimediaService multimediaService;
    private final VideoCompositionService videoCompositionService;
    private final FileService fileService;
    private final BgmResourceService bgmResourceService;
    private final SceneRepository sceneRepository;
    private final FileUrlGenerator fileUrlGenerator;
    private final com.storycraft.mapper.AttachmentMapper attachmentMapper;
    /**
     * 播放音频
     * 根据场景内容ID获取关联的配音音频播放地址
     *
     * @param req 请求参数
     * @return {@link Result}<{@link PlayAudioResp}> 音频播放地址（为空则表示生成中）
     */
    @PostMapping("/storyai/multimedia/audio/play")
    public Result<PlayAudioResp> playAudio(@RequestBody PlayAudioReq req) {
        log.info("播放音频接口调用 - sceneContentId: {}", req.getSceneContentId());
        PlayAudioResp resp = multimediaService.getAudioPlayUrl(req.getSceneContentId());
        return Result.success(resp);
    }

    /**
     * 预览场景视频 - 返回文件信息
     * 合成场景的所有资源（分镜、台词、配音、BGM）生成完整视频
     *
     * @param sceneId 场景ID
     * @return {@link Result}<{@link VideoPreviewResp}> 视频文件信息（包含fileId、downloadUrl和lastFrame）
     */
    @PostMapping("/storyai/multimedia/video/preview")
    public Result<VideoPreviewResp> previewSceneVideo(@RequestParam("sceneId") Long sceneId) {
        log.info("预览场景视频接口调用 - sceneId: {}", sceneId);
        try {
            // 1. 合成视频并获取下载URL
            String downloadUrl = videoCompositionService.composeSceneVideo(sceneId);

            // 2. 从URL中提取fileId
            String fileId = extractFileIdFromUrl(downloadUrl);

            // 3. 提取视频最后一帧
            String lastFrameUrl = null;
            try {
                // 3.1 查询场景获取userId
                SceneDO scene = sceneRepository.getById(sceneId);
                if (scene == null || scene.getUserId() == null) {
                    log.warn("场景不存在或userId为空，跳过最后一帧提取 - sceneId: {}", sceneId);
                } else {
                    String userId = scene.getUserId();

                    // 3.2 根据fileId（attachment ID）查询获取S3 objectKey
                    com.storycraft.domain.AttachmentDO attachment = attachmentMapper.selectById(Long.parseLong(fileId));
                    if (attachment == null) {
                        throw new IllegalArgumentException("附件不存在，attachmentId: " + fileId);
                    }
                    String s3ObjectKey = attachment.getFileUrl();
                    if (s3ObjectKey == null || s3ObjectKey.isEmpty()) {
                        throw new IllegalArgumentException("附件的file_url为空，attachmentId: " + fileId);
                    }
                    log.info("查询到S3对象键 - attachmentId: {}, objectKey: {}", fileId, s3ObjectKey);

                    // 3.3 下载视频文件
                    byte[] videoBytes = fileService.downloadFile(s3ObjectKey);
                    log.info("视频文件下载成功 - attachmentId: {}, objectKey: {}, size: {} bytes", fileId, s3ObjectKey, videoBytes.length);

                    // 3.4 提取最后一帧
                    byte[] lastFrameBytes = FFmpegUtil.extractLastFrameBytes(videoBytes);
                    log.info("视频最后一帧提取成功 - size: {} bytes", lastFrameBytes.length);

                    // 3.5 上传最后一帧到文件服务
                    String lastFrameFileId = fileService.uploadFile(userId, lastFrameBytes, AttachmentType.FILE_TYPE_IMAGE);
                    log.info("最后一帧上传成功 - fileId: {}", lastFrameFileId);

                    // 3.6 生成下载URL
                    lastFrameUrl = fileUrlGenerator.generateDownloadUrl(lastFrameFileId);
                    log.info("最后一帧下载URL生成成功 - url: {}", lastFrameUrl);
                }
            } catch (Exception e) {
                log.error("提取或上传视频最后一帧失败 - sceneId: {}, fileId: {}", sceneId, fileId, e);
                // 最后一帧提取失败不影响视频预览功能，继续返回视频信息
            }

            // 4. 构建响应对象
            VideoPreviewResp resp = VideoPreviewResp.builder()
                    .fileId(fileId)
                    .downloadUrl(downloadUrl)
                    .lastFrame(lastFrameUrl)
                    .fileName("scene_" + sceneId + ".mp4")
                    .build();

            log.info("场景视频合成成功 - sceneId: {}, fileId: {}, lastFrame: {}", sceneId, fileId, lastFrameUrl);
            return Result.success(resp);
        } catch (Exception e) {
            log.error("预览场景视频失败 - sceneId: {}", sceneId, e);
            return Result.fail(500, "预览场景视频失败: " + e.getMessage());
        }
    }

    /**
     * 下载场景视频 - 直接返回视频流
     * 用于浏览器直接下载或预览视频
     *
     * @param sceneId 场景ID
     * @return 视频文件流
     */
    @GetMapping("/storyai/multimedia/video/download")
    public ResponseEntity<byte[]> downloadSceneVideo(@RequestParam("sceneId") Long sceneId) {
        log.info("下载场景视频接口调用 - sceneId: {}", sceneId);
        try {
            // 1. 合成视频并获取下载URL
            String downloadUrl = videoCompositionService.composeSceneVideo(sceneId);

            // 2. 从URL中提取fileId
            // downloadUrl格式: http://xxx.com/file/download?fileId=xxx
            String fileId = extractFileIdFromUrl(downloadUrl);

            // 3. 根据fileId（attachment ID）查询获取S3 objectKey
            com.storycraft.domain.AttachmentDO attachment = attachmentMapper.selectById(Long.parseLong(fileId));
            if (attachment == null) {
                throw new IllegalArgumentException("附件不存在，attachmentId: " + fileId);
            }
            String s3ObjectKey = attachment.getFileUrl();
            if (s3ObjectKey == null || s3ObjectKey.isEmpty()) {
                throw new IllegalArgumentException("附件的file_url为空，attachmentId: " + fileId);
            }
            log.info("查询到S3对象键 - attachmentId: {}, objectKey: {}", fileId, s3ObjectKey);

            // 4. 下载视频文件
            byte[] videoContent = fileService.downloadFile(s3ObjectKey);

            // 5. 设置响应头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("video/mp4"));
            headers.setContentDispositionFormData("attachment", "scene_" + sceneId + ".mp4");
            headers.setContentLength(videoContent.length);

            log.info("场景视频下载成功 - sceneId: {}, size: {} bytes", sceneId, videoContent.length);
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(videoContent);

        } catch (Exception e) {
            log.error("下载场景视频失败 - sceneId: {}", sceneId, e);
            return ResponseEntity.internalServerError().build();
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
     * 预览剧集视频
     * 将剧集下所有场景的视频拼接成一个完整的剧集视频
     *
     * @param sceneId 场景ID
     * @return {@link Result}<{@link VideoPreviewResp}> 剧集视频文件信息
     */
    @PostMapping("/storyai/multimedia/episode/video/preview")
    public Result<VideoPreviewResp> previewEpisodeVideo(@RequestParam("sceneId") Long sceneId) {
        log.info("预览剧集视频接口调用 - sceneId: {}", sceneId);
        try {
            // 1. 根据场景ID查询场景信息，获取剧集ID
            SceneDO scene = sceneRepository.getById(sceneId);
            if (scene == null) {
                log.error("场景不存在 - sceneId: {}", sceneId);
                return Result.fail(404, "场景不存在");
            }
            Long episodeId = scene.getEpisodeId();
            if (episodeId == null) {
                log.error("场景的剧集ID为空 - sceneId: {}", sceneId);
                return Result.fail(400, "场景的剧集ID为空");
            }
            log.info("从场景获取剧集ID - sceneId: {}, episodeId: {}", sceneId, episodeId);

            // 2. 合成剧集视频并获取下载URL
            String downloadUrl = videoCompositionService.composeEpisodeVideo(episodeId);

            // 3. 从URL中提取fileId
            String fileId = extractFileIdFromUrl(downloadUrl);

            // 4. 提取视频最后一帧
            String lastFrameUrl = null;
            try {
                // 4.1 从scene获取userId
                String userId = scene.getUserId();
                if (userId == null) {
                    log.warn("场景userId为空，跳过最后一帧提取 - sceneId: {}", sceneId);
                } else {
                    // 4.2 根据fileId（attachment ID）查询获取S3 objectKey
                    com.storycraft.domain.AttachmentDO attachment = attachmentMapper.selectById(Long.parseLong(fileId));
                    if (attachment == null) {
                        throw new IllegalArgumentException("附件不存在，attachmentId: " + fileId);
                    }
                    String s3ObjectKey = attachment.getFileUrl();
                    if (s3ObjectKey == null || s3ObjectKey.isEmpty()) {
                        throw new IllegalArgumentException("附件的file_url为空，attachmentId: " + fileId);
                    }
                    log.info("查询到S3对象键 - attachmentId: {}, objectKey: {}", fileId, s3ObjectKey);

                    // 4.3 下载视频文件
                    byte[] videoBytes = fileService.downloadFile(s3ObjectKey);
                    log.info("剧集视频文件下载成功 - attachmentId: {}, objectKey: {}, size: {} bytes", fileId, s3ObjectKey, videoBytes.length);

                    // 4.4 提取最后一帧
                    byte[] lastFrameBytes = FFmpegUtil.extractLastFrameBytes(videoBytes);
                    log.info("剧集视频最后一帧提取成功 - size: {} bytes", lastFrameBytes.length);

                    // 4.5 上传最后一帧到文件服务
                    String lastFrameFileId = fileService.uploadFile(userId, lastFrameBytes, AttachmentType.FILE_TYPE_IMAGE);
                    log.info("最后一帧上传成功 - fileId: {}", lastFrameFileId);

                    // 4.6 生成下载URL
                    lastFrameUrl = fileUrlGenerator.generateDownloadUrl(lastFrameFileId);
                    log.info("最后一帧下载URL生成成功 - url: {}", lastFrameUrl);
                }
            } catch (Exception e) {
                log.error("提取或上传剧集视频最后一帧失败 - sceneId: {}, episodeId: {}, fileId: {}", sceneId, episodeId, fileId, e);
                // 最后一帧提取失败不影响视频预览功能，继续返回视频信息
            }

            // 5. 构建响应对象
            VideoPreviewResp resp = VideoPreviewResp.builder()
                    .fileId(fileId)
                    .downloadUrl(downloadUrl)
                    .lastFrame(lastFrameUrl)
                    .fileName("episode_" + episodeId + ".mp4")
                    .build();

            log.info("剧集视频合成成功 - sceneId: {}, episodeId: {}, fileId: {}, lastFrame: {}", sceneId, episodeId, fileId, lastFrameUrl);
            return Result.success(resp);
        } catch (Exception e) {
            log.error("预览剧集视频失败 - sceneId: {}", sceneId, e);
            return Result.fail(500, "预览剧集视频失败: " + e.getMessage());
        }
    }

    /**
     * 查询BGM/音效列表
     * 根据用户ID查询,支持按音频类型(BGM/音效)和状态筛选
     *
     * @param req 查询请求
     * @return {@link Result}<{@link List}<{@link BgmResourceResp}>>
     */
    @PostMapping("/storyai/bgm/list")
    public Result<List<BgmResourceResp>> queryBgmList(@RequestBody @Validated QueryBgmListReq req) {
        log.info("查询BGM/音效列表 - seriesId: {}",req.getSeriesId());

        List<BgmResourceResp> bgmList = bgmResourceService.queryBgmList(req);
        return Result.success(bgmList);
    }
}
