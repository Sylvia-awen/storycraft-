package com.storycraft.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.storycraft.domain.QuestionDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface QuestionMapper extends BaseMapper<QuestionDO> {
}