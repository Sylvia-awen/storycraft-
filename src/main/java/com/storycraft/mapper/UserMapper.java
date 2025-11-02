package com.storycraft.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.storycraft.domain.UserDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户 Mapper
 *
 * @author szzj
 * @date 2025-10-30
 */
@Mapper
public interface UserMapper extends BaseMapper<UserDO> {

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息
     */
    UserDO selectByUsername(@Param("username") String username);
}