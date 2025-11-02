package com.storycraft.service;

import java.util.List;
import java.util.Map;

/**
 * 登录服务接口
 *
 * @author szzj
 * @date 2025-10-30
 */
public interface LoginService {

    /**
     * 用户登录
     *
     * @param username 用户名
     * @param password 密码
     * @return 登录成功后返回用户ID
     * @throws Exception 登录失败抛出异常
     */
    Integer login(String username, String password);

    /**
     * 用户登出
     *
     * @param userId 用户ID
     */
    void logout(Integer userId);

    /**
     * 获取所有在线用户列表
     *
     * @return 在线用户列表
     */
    List<Map<String, Object>> getOnlineUsers();

    /**
     * 检查用户是否在线
     *
     * @param userId 用户ID
     * @return 是否在线
     */
    boolean isUserOnline(Integer userId);

    /**
     * 更新用户心跳时间
     *
     * @param userId 用户ID
     */
    void updateUserHeartbeat(Integer userId);

    /**
     * 检查并清除超时的在线用户（超过30分钟未心跳）
     */
    void cleanupTimeoutUsers();
}
