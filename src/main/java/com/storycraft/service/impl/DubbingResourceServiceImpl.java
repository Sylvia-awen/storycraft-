package com.storycraft.service.impl;

import com.storycraft.common.AudioDurationParser;
import com.storycraft.domain.DubbingResourceDO;
import com.storycraft.mapper.DubbingResourceMapper;
import com.storycraft.service.DubbingResourceService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 配音资源服务实现类
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Service
@AllArgsConstructor
public class DubbingResourceServiceImpl implements DubbingResourceService {

    private final DubbingResourceMapper dubbingResourceMapper;

    @Override
    public Long createDubbingResource(Long sceneId, Long subtitleId, String voiceId,
                                     String fileId, String roleName, String textContent,
                                     byte[] audioBytes, Double speed, int pitch,
                                     Double volume, String emotion) {
        log.info("创建配音资源 - sceneId: {}, voiceId: {}, roleName: {}", sceneId, voiceId, roleName);

        // 自动解析音频时长
        Long duration = AudioDurationParser.parseDuration(audioBytes);

        DubbingResourceDO dubbing = new DubbingResourceDO();
        dubbing.setSceneId(sceneId);
        dubbing.setSubtitleId(subtitleId);
        dubbing.setVoiceId(voiceId);
        dubbing.setFileId(fileId);
        dubbing.setRoleName(roleName);
        dubbing.setTextContent(textContent);
        dubbing.setDuration(duration);
        dubbing.setSpeed(speed);
        dubbing.setPitch(pitch);
        dubbing.setVolume(volume);
        dubbing.setEmotion(emotion);
        dubbing.setStatus(1); // 1-已生成
        dubbing.setCreateTime(LocalDateTime.now());
        dubbing.setUpdateTime(LocalDateTime.now());

        dubbingResourceMapper.insert(dubbing);
        log.info("配音资源创建成功 - id: {}, duration: {}", dubbing.getId(), duration);

        return dubbing.getId();
    }

    @Override
    public Long createDubbingResourceWithTimeline(Long sceneId, Long subtitleId, String voiceId,
                                                 String fileId, String roleName, String textContent,
                                                 byte[] audioBytes, Double speed, int pitch,
                                                 Double volume, String emotion,
                                                 Long startTime, Long endTime) {
        log.info("创建配音资源（含时间轴） - sceneId: {}, voiceId: {}, roleName: {}, startTime: {}ms, endTime: {}ms",
                sceneId, voiceId, roleName, startTime, endTime);

        // 自动解析音频时长
        Long duration = AudioDurationParser.parseDuration(audioBytes);

        DubbingResourceDO dubbing = new DubbingResourceDO();
        dubbing.setSceneId(sceneId);
        dubbing.setSubtitleId(subtitleId);
        dubbing.setVoiceId(voiceId);
        dubbing.setFileId(fileId);
        dubbing.setRoleName(roleName);
        dubbing.setTextContent(textContent);
        dubbing.setDuration(duration);
        dubbing.setStartTime(startTime);  // 设置开始时间（毫秒）
        dubbing.setEndTime(endTime);      // 设置结束时间（毫秒）
        dubbing.setSpeed(speed);
        dubbing.setPitch(pitch);
        dubbing.setVolume(volume);
        dubbing.setEmotion(emotion);
        dubbing.setStatus(1); // 1-已生成
        dubbing.setCreateTime(LocalDateTime.now());
        dubbing.setUpdateTime(LocalDateTime.now());

        dubbingResourceMapper.insert(dubbing);
        log.info("配音资源创建成功（含时间轴） - id: {}, duration: {}ms, startTime: {}ms, endTime: {}ms",
                dubbing.getId(), duration, startTime, endTime);

        return dubbing.getId();
    }
}
