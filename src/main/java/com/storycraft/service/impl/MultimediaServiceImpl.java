package com.storycraft.service.impl;

import com.storycraft.common.FileUrlGenerator;
import com.storycraft.domain.DubbingResourceDO;
import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.mapper.DubbingResourceMapper;
import com.storycraft.mapper.SubtitleContentMapper;
import com.storycraft.service.MultimediaService;
import com.storycraft.web.dto.file.PlayAudioResp;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 多媒体服务实现类
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Service
@AllArgsConstructor
public class MultimediaServiceImpl implements MultimediaService {

    private final SubtitleContentMapper subtitleContentMapper;
    private final DubbingResourceMapper dubbingResourceMapper;
    private final FileUrlGenerator fileUrlGenerator;

    @Override
    public PlayAudioResp getAudioPlayUrl(Long subtitleId) {
        log.info("查询音频播放地址 - subtitleId: {}", subtitleId);

        try {
            // 1. 查询字幕内容
            SubtitleContentDO subtitle = subtitleContentMapper.selectById(subtitleId);
            if (subtitle == null) {
                log.warn("字幕内容不存在 - subtitleId: {}", subtitleId);
                return PlayAudioResp.builder().audioUrl(null).build();
            }

            Integer scriptType = subtitle.getScriptType();
            if (scriptType == null || scriptType == 1) {
                log.warn("场景语言不是音频 - subtitleId: {}, scriptType: {}", subtitleId, scriptType);
                return PlayAudioResp.builder().audioUrl(null).build();
            }

            String fileId;
            if (scriptType == 3) {
                fileId = subtitle.getFileId();
            } else {
                // 2. 如果配音资源ID为空，返回null（表示生成中）
                if (subtitle.getDubbingResourceId() == null) {
                    log.info("未找到配音资源 - subtitleId: {}", subtitleId);
                    return PlayAudioResp.builder().audioUrl(null).build();
                }
                // 3. 查询配音资源
                DubbingResourceDO dubbingResource = dubbingResourceMapper.selectById(subtitle.getDubbingResourceId());
                if (dubbingResource == null || dubbingResource.getFileId() == null) {
                    log.info("配音资源不存在或文件ID为空 - dubbingResourceId: {}", subtitle.getDubbingResourceId());
                    return PlayAudioResp.builder().audioUrl(null).build();
                }
                fileId = dubbingResource.getFileId();
            }
            // 4. 生成音频播放URL
            String audioUrl = fileUrlGenerator.generateDownloadUrl(fileId);
            log.info("获取音频播放地址成功 - subtitleId: {}, audioUrl: {}", subtitleId, audioUrl);
            return PlayAudioResp.builder().audioUrl(audioUrl).build();
        } catch (Exception e) {
            log.error("查询音频播放地址失败 - subtitleId: {}", subtitleId, e);
            throw new RuntimeException("查询音频播放地址失败: " + e.getMessage(), e);
        }
    }
}
