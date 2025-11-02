package com.storycraft.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.domain.EpisodeDO;
import com.storycraft.mapper.EpisodeMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Episode 仓储
 * 负责剧集数据的持久化与查询（MVC架构 - 单表操作）
 *
 * @author szzj
 * @date 2025/01/02
 */
@Component
@AllArgsConstructor
public class EpisodeRepository {

    private final EpisodeMapper episodeMapper;

    /**
     * 保存剧集
     */
    @Transactional(rollbackFor = Exception.class)
    public Long save(EpisodeDO episodeDO) {
        if (episodeDO == null) {
            return null;
        }

        if (episodeDO.getId() != null) {
            episodeMapper.updateById(episodeDO);
        } else {
            episodeMapper.insert(episodeDO);
        }

        return episodeDO.getId();
    }

    /**
     * 根据剧集ID查询
     */
    public EpisodeDO getById(Long episodeId) {
        if (episodeId == null) {
            return null;
        }
        return episodeMapper.selectById(episodeId);
    }

    /**
     * 根据系列ID查询所有剧集
     */
    public List<EpisodeDO> listBySeriesId(Long seriesId) {
        if (seriesId == null) {
            return new ArrayList<>();
        }

        return episodeMapper.selectList(
                new LambdaQueryWrapper<EpisodeDO>()
                        .eq(EpisodeDO::getSeriesId, seriesId)
                        .orderByAsc(EpisodeDO::getEpisodeNumber));
    }

    /**
     * 删除剧集 (依赖数据库外键级联删除场景)
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long episodeId) {
        if (episodeId == null) {
            return;
        }

        // 数据库外键设置了 ON DELETE CASCADE,会自动级联删除场景
        episodeMapper.deleteById(episodeId);
    }
}
