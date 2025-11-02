package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.domain.VoiceResourceDO;
import com.storycraft.mapper.VoiceResourceMapper;
import com.storycraft.service.VoiceResourceService;
import com.storycraft.web.dto.voice.QueryVoiceListReq;
import com.storycraft.web.dto.voice.UpdateVoiceReq;
import com.storycraft.web.dto.voice.VoiceResourceResp;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 音色资源服务实现类
 *
 * @author szzj
 * @date 2025/10/10
 */
@Slf4j
@Service
@AllArgsConstructor
public class VoiceResourceServiceImpl implements VoiceResourceService {

    private final VoiceResourceMapper voiceResourceMapper;
    private final FileUrlGenerator fileUrlGenerator;

    @Override
    public String createOrGetVoiceResource(String voiceId, String voiceName, String voiceDescription,
                                           String voiceSource, Long parentVoiceId, String sampleAudioId, String userId, Long seriesId) {
        log.info("创建或获取音色资源 - voiceId: {}, voiceName: {}, voiceSource: {}", voiceId, voiceName, voiceSource);

        // 先查询是否已存在
        boolean exists = existsByVoiceId(voiceId);
        if (exists) {
            log.info("音色资源已存在 - voiceId: {}", voiceId);
            return voiceId;
        }

        // 创建新的音色资源
        VoiceResourceDO voiceResource = new VoiceResourceDO();
        voiceResource.setVoiceId(voiceId);
        voiceResource.setVoiceName(voiceName);
        voiceResource.setVoiceDescription(voiceDescription);
        voiceResource.setVoiceSource(voiceSource != null ? voiceSource : "SYSTEM");
        voiceResource.setParentVoiceId(parentVoiceId);
        voiceResource.setSampleAudioId(sampleAudioId);
        voiceResource.setUserId(userId);
        voiceResource.setStatus(2); // 2-未设置（新创建的音色默认未设置）
        voiceResource.setCreateTime(LocalDateTime.now());
        voiceResource.setUpdateTime(LocalDateTime.now());
        voiceResource.setSeriesId(seriesId);
        voiceResourceMapper.insert(voiceResource);
        log.info("音色资源创建成功 - voiceId: {}", voiceId);

        return voiceId;
    }

    @Override
    public boolean existsByVoiceId(String voiceId) {
        LambdaQueryWrapper<VoiceResourceDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VoiceResourceDO::getVoiceId, voiceId);
        wrapper.eq(VoiceResourceDO::getStatus, 1); // 只查询已设置的

        return voiceResourceMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void updateVoiceResource(UpdateVoiceReq req) {
        log.info("更新音色资源 - voiceId: {}, voiceName: {}, status: {}",
                req.getVoiceId(), req.getVoiceName(), req.getStatus());

        // 查询音色资源是否存在
        LambdaQueryWrapper<VoiceResourceDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VoiceResourceDO::getVoiceId, req.getVoiceId());
        VoiceResourceDO voiceResource = voiceResourceMapper.selectOne(wrapper);

        if (voiceResource == null) {
            throw new IllegalArgumentException("音色资源不存在，voiceId: " + req.getVoiceId());
        }

        // 更新字段
        if (req.getVoiceName() != null && !req.getVoiceName().isEmpty()) {
            voiceResource.setVoiceName(req.getVoiceName());
        }
        if (req.getVoiceDescription() != null) {
            voiceResource.setVoiceDescription(req.getVoiceDescription());
        }
        if (req.getStatus() != null) {
            voiceResource.setStatus(req.getStatus());
        }
        voiceResource.setUpdateTime(LocalDateTime.now());

        voiceResourceMapper.updateById(voiceResource);
        log.info("音色资源更新成功 - voiceId: {}", req.getVoiceId());
    }

    @Override
    public List<VoiceResourceResp> queryVoiceList(QueryVoiceListReq req) {
        log.info("查询音色列表 - seriesId: {}, status: {}",
                req.getSeriesId(), req.getStatus());

        LambdaQueryWrapper<VoiceResourceDO> wrapper = new LambdaQueryWrapper<>();
//        wrapper.eq(VoiceResourceDO::getSeriesId, req.getSeriesId());

        // 状态筛选
        wrapper.eq(req.getStatus() != null, VoiceResourceDO::getStatus, req.getStatus());

        wrapper.orderByDesc(VoiceResourceDO::getCreateTime);

        List<VoiceResourceDO> voiceResourceList = voiceResourceMapper.selectList(wrapper);

        // 转换为响应对象
        List<VoiceResourceResp> respList = voiceResourceList.stream()
                .map(this::convertToResp)
                .collect(Collectors.toList());

        log.info("查询音色列表成功 - 数量: {}", respList.size());
        return respList;
    }

    @Override
    public void deleteVoiceResource(String voiceId) {
        log.info("删除音色资源 - voiceId: {}", voiceId);

        // 查询音色资源是否存在
        LambdaQueryWrapper<VoiceResourceDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VoiceResourceDO::getVoiceId, voiceId);
        VoiceResourceDO voiceResource = voiceResourceMapper.selectOne(wrapper);

        if (voiceResource == null) {
            throw new IllegalArgumentException("音色资源不存在，voiceId: " + voiceId);
        }

        // 物理删除
        voiceResourceMapper.deleteById(voiceResource.getId());
        log.info("音色资源删除成功 - voiceId: {}", voiceId);
    }

    /**
     * 转换为响应对象
     */
    private VoiceResourceResp convertToResp(VoiceResourceDO voiceResource) {
        VoiceResourceResp resp = new VoiceResourceResp();
        resp.setVoiceId(voiceResource.getVoiceId());
        resp.setVoiceName(voiceResource.getVoiceName());
        resp.setParentVoiceId(voiceResource.getParentVoiceId());
        resp.setVoiceDescription(voiceResource.getVoiceDescription());
        resp.setVoiceSource(voiceResource.getVoiceSource());
        resp.setSampleAudioId(voiceResource.getSampleAudioId());
        resp.setUserId(voiceResource.getUserId());
        resp.setStatus(voiceResource.getStatus());
        resp.setCreateTime(voiceResource.getCreateTime());
        resp.setUpdateTime(voiceResource.getUpdateTime());

        // 生成试听音频下载URL
        if (voiceResource.getSampleAudioId() != null && !voiceResource.getSampleAudioId().isEmpty()) {
            resp.setSampleAudioUrl(fileUrlGenerator.generateDownloadUrl(voiceResource.getSampleAudioId()));
        }

        // 设置状态描述
        if (voiceResource.getStatus() != null) {
            resp.setStatusDesc(voiceResource.getStatus() == 1 ? "已设置" : "未设置");
        }

        return resp;
    }
}
