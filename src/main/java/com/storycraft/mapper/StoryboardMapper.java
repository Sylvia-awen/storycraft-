package com.storycraft.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.storycraft.domain.StoryboardDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StoryboardMapper extends BaseMapper<StoryboardDO> {
}