package com.storycraft.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.domain.SceneDO;
import com.storycraft.mapper.SceneMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Scene 仓储
 * 负责场景数据的持久化与查询（MVC架构 - 单表操作）
 *
 * @author szzj
 * @date 2025/01/02
 */
@Component
@AllArgsConstructor
public class SceneRepository {

    private final SceneMapper sceneMapper;

    /**
     * 保存场景
     */
    @Transactional(rollbackFor = Exception.class)
    public Long save(SceneDO sceneDO) {
        if (sceneDO == null) {
            return null;
        }

        if (sceneDO.getId() != null) {
            sceneMapper.updateById(sceneDO);
        } else {
            sceneMapper.insert(sceneDO);
        }

        return sceneDO.getId();
    }

    /**
     * 根据场景ID查询
     */
    public SceneDO getById(Long sceneId) {
        if (sceneId == null) {
            return null;
        }
        return sceneMapper.selectById(sceneId);
    }

    /**
     * 根据剧集ID查询所有场景
     */
    public List<SceneDO> listByEpisodeId(Long episodeId) {
        if (episodeId == null) {
            return new ArrayList<>();
        }

        return sceneMapper.selectList(
                new LambdaQueryWrapper<SceneDO>()
                        .eq(SceneDO::getEpisodeId, episodeId)
                        .orderByAsc(SceneDO::getSceneOrder));
    }

    /**
     * 查询所有场景
     */
    public List<SceneDO> listAll() {
        return sceneMapper.selectList(null);
    }

    /**
     * 删除场景
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long sceneId) {
        if (sceneId == null) {
            return;
        }
        sceneMapper.deleteById(sceneId);
    }
}
