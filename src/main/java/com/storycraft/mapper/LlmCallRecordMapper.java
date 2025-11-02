package com.storycraft.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.storycraft.domain.LlmCallRecordDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * LLM调用记录Mapper接口
 *
 * @author szzj
 * @date 2025/10/18
 */
@Mapper
public interface LlmCallRecordMapper extends BaseMapper<LlmCallRecordDO> {
}
