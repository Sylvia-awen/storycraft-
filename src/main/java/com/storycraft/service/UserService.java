package com.storycraft.service;

import com.storycraft.domain.UserDO;

/**
 * 用户服务接口
 *
 * @author szzj
 * @date 2025-10-30
 */
public interface UserService {

    /**
     * 根据用户名获取用户信息
     *
     * @param username 用户名
     * @return 用户信息
     */
    UserDO getUserByUsername(String username);

    /**
     * 根据用户ID获取用户信息
     *
     * @param userId 用户ID
     * @return 用户信息
     */
    UserDO getUserById(Integer userId);

    /**
     * 更新用户在线状态和心跳时间
     *
     * @param userId 用户ID
     * @param onlineStatus 在线状态（0-离线, 1-在线）
     */
    void updateOnlineStatus(Integer userId, Integer onlineStatus);

    /**
     * 注册用户
     *
     * @param username 用户名
     * @param password 密码
     * @return 注册成功返回 true，用户名已存在返回 false
     */
    boolean register(String username, String password);
}
