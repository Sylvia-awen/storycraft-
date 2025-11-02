package com.storycraft.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.storycraft.domain.LoginLogDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志 Mapper
 *
 * @author szzj
 * @date 2025-10-30
 */
@Mapper
public interface LoginLogMapper extends BaseMapper<LoginLogDO> {
}