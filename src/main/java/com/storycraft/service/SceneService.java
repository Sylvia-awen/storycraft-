package com.storycraft.service;

import com.storycraft.dto.SceneResourcesDTO;

/**
 * 场景服务接口
 *
 * @author szzj
 * @date 2025/10/10
 */
public interface SceneService {

    /**
     * 查询场景下所有资源
     * 包括：台词、分镜、配音资源、BGM资源
     *
     * @param sceneId 场景ID
     * @return 场景资源聚合对象
     */
    SceneResourcesDTO getSceneResources(Long sceneId);
}
