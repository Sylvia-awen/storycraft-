package com.storycraft.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.storycraft.domain.SceneDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 场景Mapper接口
 *
 * @author szzj
 * @date 2025/10/02
 */
@Mapper
public interface SceneMapper extends BaseMapper<SceneDO> {
}
