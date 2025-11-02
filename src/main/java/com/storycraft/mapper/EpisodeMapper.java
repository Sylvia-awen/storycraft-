package com.storycraft.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.storycraft.domain.EpisodeDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 剧集Mapper接口
 *
 * @author szzj
 * @date 2025/10/02
 */
@Mapper
public interface EpisodeMapper extends BaseMapper<EpisodeDO> {
}
