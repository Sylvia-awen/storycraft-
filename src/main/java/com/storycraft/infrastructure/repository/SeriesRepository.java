package com.storycraft.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.domain.SeriesDO;
import com.storycraft.mapper.SeriesMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Series 仓储
 * 负责系列数据的持久化与查询（MVC架构 - 单表操作）
 *
 * @author szzj
 * @date 2025/01/02
 */
@Component
@AllArgsConstructor
public class SeriesRepository {

    private final SeriesMapper seriesMapper;

    /**
     * 保存系列
     */
    @Transactional(rollbackFor = Exception.class)
    public Long save(SeriesDO seriesDO) {
        if (seriesDO == null) {
            return null;
        }

        if (seriesDO.getId() != null) {
            seriesMapper.updateById(seriesDO);
        } else {
            seriesMapper.insert(seriesDO);
        }

        return seriesDO.getId();
    }

    /**
     * 根据系列ID查询
     */
    public SeriesDO getById(Long seriesId) {
        if (seriesId == null) {
            return null;
        }
        return seriesMapper.selectById(seriesId);
    }

    /**
     * 根据用户ID查询所有系列
     */
    public List<SeriesDO> listByUserId(String userId) {
        if (userId == null || userId.isEmpty()) {
            return new ArrayList<>();
        }

        return seriesMapper.selectList(
                new LambdaQueryWrapper<SeriesDO>()
                        .eq(SeriesDO::getUserId, userId)
                        .orderByDesc(SeriesDO::getCreateTime));
    }

    /**
     * 根据用户ID和生成状态查询系列
     */
    public List<SeriesDO> listByUserIdAndStatus(String userId, String generationStatus) {
        if (userId == null || userId.isEmpty()) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<SeriesDO> wrapper = new LambdaQueryWrapper<SeriesDO>()
                .eq(SeriesDO::getUserId, userId)
                .orderByDesc(SeriesDO::getCreateTime);

        if (generationStatus != null && !generationStatus.isEmpty()) {
            wrapper.eq(SeriesDO::getGenerationStatus, generationStatus);
        }

        return seriesMapper.selectList(wrapper);
    }

    /**
     * 更新系列生成状态
     */
    public void updateStatus(Long seriesId, String generationStatus) {
        if (seriesId == null || generationStatus == null) {
            return;
        }

        SeriesDO seriesDO = new SeriesDO();
        seriesDO.setId(seriesId);
        seriesDO.setGenerationStatus(generationStatus);
        seriesMapper.updateById(seriesDO);
    }

    /**
     * 删除系列 (依赖数据库外键级联删除剧集和场景)
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long seriesId) {
        if (seriesId == null) {
            return;
        }

        // 数据库外键设置了 ON DELETE CASCADE,会自动级联删除剧集和场景
        seriesMapper.deleteById(seriesId);
    }
}
