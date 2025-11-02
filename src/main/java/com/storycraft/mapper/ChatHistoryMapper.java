package com.storycraft.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.storycraft.domain.ChatHistoryDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 对话历史记录 Mapper
 *
 * @author szzj
 * @date 2025/10/06
 */
@Mapper
public interface ChatHistoryMapper extends BaseMapper<ChatHistoryDO> {
}
