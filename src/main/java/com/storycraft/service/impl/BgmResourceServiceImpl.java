package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.common.AudioDurationParser;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.domain.BgmResourceDO;
import com.storycraft.mapper.BgmResourceMapper;
import com.storycraft.service.BgmResourceService;
import com.storycraft.web.dto.bgm.BgmResourceResp;
import com.storycraft.web.dto.bgm.QueryBgmListReq;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * BGM资源服务实现类
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Service
@AllArgsConstructor
public class BgmResourceServiceImpl implements BgmResourceService {

    private final BgmResourceMapper bgmResourceMapper;
    private final FileUrlGenerator fileUrlGenerator;

    @Override
    public Long createBgmResource(String userId, Long seriesId, String fileId,
                                  String prompt, String style, String mood,
                                  byte[] audioBytes, Integer loopEnabled, Double volume,
                                  Integer fadeIn, Integer fadeOut, Long startTime, Long endTime) {
        log.info("创建BGM资源 - userId: {}, style: {}, startTime: {}, endTime: {}",
                userId, style, startTime, endTime);

        // 自动解析音频时长
        Long duration = AudioDurationParser.parseDuration(audioBytes);

        BgmResourceDO bgm = new BgmResourceDO();
        bgm.setUserId(userId);
        bgm.setFileId(fileId);
        bgm.setPrompt(prompt);
        bgm.setStyle(style);
        bgm.setMood(mood);
        bgm.setDuration(duration);
        bgm.setStartTime(startTime);  // 设置开始时间（可选）
        bgm.setEndTime(endTime);      // 设置结束时间（可选）
        bgm.setLoopEnabled(loopEnabled);
        bgm.setVolume(volume);
        bgm.setFadeIn(fadeIn);
        bgm.setFadeOut(fadeOut);
        bgm.setStatus(1); // 1-已生成
        bgm.setCreateTime(LocalDateTime.now());
        bgm.setSeriesId(seriesId);
        bgm.setUpdateTime(LocalDateTime.now());

        bgmResourceMapper.insert(bgm);
        log.info("BGM资源创建成功 - id: {}, duration: {}, startTime: {}, endTime: {}",
                bgm.getId(), duration, startTime, endTime);

        return bgm.getId();
    }

    @Override
    public List<BgmResourceResp> queryBgmList(QueryBgmListReq req) {
        log.info("查询BGM列表 - seriesId: {}", req.getSeriesId());

        LambdaQueryWrapper<BgmResourceDO> bgmWrapper = new LambdaQueryWrapper<>();
        bgmWrapper.eq(BgmResourceDO::getSeriesId, req.getSeriesId());


        bgmWrapper.orderByDesc(BgmResourceDO::getCreateTime);

        List<BgmResourceDO> bgmResourceList = bgmResourceMapper.selectList(bgmWrapper);

        // 3. 转换为响应对象
        List<BgmResourceResp> respList = bgmResourceList.stream()
                .map(this::convertToResp)
                .collect(Collectors.toList());

        log.info("查询BGM列表成功 - 数量: {}", respList.size());
        return respList;
    }

    /**
     * 转换为响应对象
     */
    private BgmResourceResp convertToResp(BgmResourceDO bgmResource) {
        BgmResourceResp resp = new BgmResourceResp();
        resp.setId(bgmResource.getId());
        resp.setUserId(bgmResource.getUserId());
        resp.setAttachmentId(bgmResource.getFileId());
        resp.setAudioName(bgmResource.getAudioName());
        resp.setPrompt(bgmResource.getPrompt());
        resp.setStyle(bgmResource.getStyle());
        resp.setMood(bgmResource.getMood());
        resp.setDuration(bgmResource.getDuration());
        resp.setStartTime(bgmResource.getStartTime());
        resp.setEndTime(bgmResource.getEndTime());
        resp.setLoopEnabled(bgmResource.getLoopEnabled());
        resp.setVolume(bgmResource.getVolume());
        resp.setFadeIn(bgmResource.getFadeIn());
        resp.setFadeOut(bgmResource.getFadeOut());
        resp.setStatus(bgmResource.getStatus());
        resp.setCreateTime(bgmResource.getCreateTime());
        resp.setUpdateTime(bgmResource.getUpdateTime());

        // 生成音频下载URL
        if (bgmResource.getFileId() != null && !bgmResource.getFileId().isEmpty()) {
            resp.setAudioUrl(fileUrlGenerator.generateDownloadUrl(bgmResource.getFileId()));
        }

        // 设置状态描述
        if (bgmResource.getStatus() != null) {
            String statusDesc = switch (bgmResource.getStatus()) {
                case 1 -> "已生成";
                case 2 -> "生成中";
                case 3 -> "失败";
                default -> "未知";
            };
            resp.setStatusDesc(statusDesc);
        }

        // 格式化时长
        if (bgmResource.getDuration() != null) {
            resp.setDurationDesc(formatDuration(bgmResource.getDuration()));
        }

        return resp;
    }

    /**
     * 格式化时长(毫秒转为 MM:SS.mmm)
     */
    private String formatDuration(Long durationMillis) {
        long totalSeconds = durationMillis / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        long millis = durationMillis % 1000;
        return String.format("%02d:%02d.%03d", minutes, seconds, millis);
    }
}
