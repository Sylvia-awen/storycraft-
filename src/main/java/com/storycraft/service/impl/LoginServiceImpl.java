package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.domain.LoginLogDO;
import com.storycraft.domain.UserDO;
import com.storycraft.mapper.LoginLogMapper;
import com.storycraft.service.LoginService;
import com.storycraft.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录服务实现
 * 使用Map存储在线用户信息，key为userId，value为用户信息和最后心跳时间
 *
 * @author szzj
 * @date 2025-10-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoginServiceImpl implements LoginService {

    private final UserService userService;
    private final LoginLogMapper loginLogMapper;

    /**
     * 在线用户会话存储
     * key: userId, value: {userId, username, loginTime, lastHeartbeat}
     */
    private final ConcurrentHashMap<Integer, Map<String, Object>> onlineUsers = new ConcurrentHashMap<>();

    /**
     * 登录超时时间（分钟）
     */
    private static final long LOGIN_TIMEOUT_MINUTES = 30;

    @Override
    public Integer login(String username, String password) {
        try {
            // 检查用户名和密码不能为空
            if (username == null || username.trim().isEmpty()) {
                log.warn("登录失败: 用户名为空");
                return null;
            }
            if (password == null || password.trim().isEmpty()) {
                log.warn("登录失败: 密码为空");
                return null;
            }

            // 获取用户信息
            UserDO user = userService.getUserByUsername(username);
            if (user == null) {
                log.warn("登录失败: 用户不存在 - username: {}", username);
                recordLoginLog(null, username, password, 0, "用户不存在");
                return null;
            }

            // 验证密码（明文比较）
            if (!password.equals(user.getPassword())) {
                log.warn("登录失败: 密码错误 - username: {}, userId: {}", username, user.getId());
                recordLoginLog(user.getId(), username, password, 0, "密码错误");
                return null;
            }

            // 登录成功，更新用户状态
            Integer userId = user.getId();

            // 更新用户在线状态
            userService.updateOnlineStatus(userId, 1);

            // 添加到在线用户集合
            Map<String, Object> sessionInfo = new HashMap<>();
            sessionInfo.put("userId", userId);
            sessionInfo.put("username", username);
            sessionInfo.put("loginTime", LocalDateTime.now());
            sessionInfo.put("lastHeartbeat", LocalDateTime.now());
            onlineUsers.put(userId, sessionInfo);

            // 记录成功的登录日志
            recordLoginLog(userId, username, null, 1, null);

            log.info("用户登录成功 - userId: {}, username: {}", userId, username);
            return userId;

        } catch (Exception e) {
            log.error("登录处理异常 - username: {}", username, e);
            return null;
        }
    }

    @Override
    public void logout(Integer userId) {
        try {
            if (userId == null) {
                log.warn("登出失败: userId为空");
                return;
            }

            // 从在线用户集合中移除
            Map<String, Object> sessionInfo = onlineUsers.remove(userId);
            if (sessionInfo != null) {
                String username = (String) sessionInfo.get("username");
                log.info("用户登出成功 - userId: {}, username: {}", userId, username);

                // 更新用户离线状态
                userService.updateOnlineStatus(userId, 0);

                // 更新登录日志的登出时间
                updateLogoutTime(userId);
            } else {
                log.warn("登出时用户不在线 - userId: {}", userId);
            }
        } catch (Exception e) {
            log.error("登出处理异常 - userId: {}", userId, e);
        }
    }

    @Override
    public List<Map<String, Object>> getOnlineUsers() {
        try {
            // 先清理超时用户
            cleanupTimeoutUsers();

            // 返回在线用户列表
            List<Map<String, Object>> userList = new ArrayList<>();
            for (Map<String, Object> sessionInfo : onlineUsers.values()) {
                Map<String, Object> userInfo = new HashMap<>();
                userInfo.put("userId", sessionInfo.get("userId"));
                userInfo.put("username", sessionInfo.get("username"));
                userInfo.put("loginTime", sessionInfo.get("loginTime"));
                userInfo.put("lastHeartbeat", sessionInfo.get("lastHeartbeat"));
                userList.add(userInfo);
            }

            log.info("获取在线用户列表 - 总数: {}", userList.size());
            return userList;
        } catch (Exception e) {
            log.error("获取在线用户列表失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public boolean isUserOnline(Integer userId) {
        try {
            if (userId == null) {
                return false;
            }

            // 检查用户是否在在线列表中
            if (!onlineUsers.containsKey(userId)) {
                return false;
            }

            // 检查是否超时
            Map<String, Object> sessionInfo = onlineUsers.get(userId);
            LocalDateTime lastHeartbeat = (LocalDateTime) sessionInfo.get("lastHeartbeat");
            long minutesSinceHeartbeat = ChronoUnit.MINUTES.between(lastHeartbeat, LocalDateTime.now());

            if (minutesSinceHeartbeat > LOGIN_TIMEOUT_MINUTES) {
                // 用户已超时，从在线列表中移除
                onlineUsers.remove(userId);
                userService.updateOnlineStatus(userId, 0);
                log.info("用户会话已超时，已移除 - userId: {}, 最后心跳: {}", userId, lastHeartbeat);
                return false;
            }

            return true;
        } catch (Exception e) {
            log.error("检查用户在线状态异常 - userId: {}", userId, e);
            return false;
        }
    }

    @Override
    public void updateUserHeartbeat(Integer userId) {
        try {
            if (userId == null) {
                return;
            }

            Map<String, Object> sessionInfo = onlineUsers.get(userId);
            if (sessionInfo != null) {
                sessionInfo.put("lastHeartbeat", LocalDateTime.now());
                log.debug("更新用户心跳 - userId: {}", userId);
            }
        } catch (Exception e) {
            log.error("更新用户心跳异常 - userId: {}", userId, e);
        }
    }

    @Override
    public void cleanupTimeoutUsers() {
        try {
            LocalDateTime now = LocalDateTime.now();
            List<Integer> timeoutUserIds = new ArrayList<>();

            // 查找所有超时的用户
            for (Map.Entry<Integer, Map<String, Object>> entry : onlineUsers.entrySet()) {
                Integer userId = entry.getKey();
                Map<String, Object> sessionInfo = entry.getValue();
                LocalDateTime lastHeartbeat = (LocalDateTime) sessionInfo.get("lastHeartbeat");

                long minutesSinceHeartbeat = ChronoUnit.MINUTES.between(lastHeartbeat, now);
                if (minutesSinceHeartbeat > LOGIN_TIMEOUT_MINUTES) {
                    timeoutUserIds.add(userId);
                }
            }

            // 移除超时的用户
            for (Integer userId : timeoutUserIds) {
                Map<String, Object> sessionInfo = onlineUsers.remove(userId);
                if (sessionInfo != null) {
                    String username = (String) sessionInfo.get("username");
                    log.info("清理超时用户 - userId: {}, username: {}", userId, username);
                    userService.updateOnlineStatus(userId, 0);
                }
            }

            if (!timeoutUserIds.isEmpty()) {
                log.info("清理超时用户完成 - 清理数量: {}", timeoutUserIds.size());
            }

        } catch (Exception e) {
            log.error("清理超时用户异常", e);
        }
    }

    /**
     * 记录登录日志
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param password 密码（仅用于记录尝试，不保存）
     * @param loginStatus 登录状态（1-成功, 0-失败）
     * @param failureReason 失败原因
     */
    private void recordLoginLog(Integer userId, String username, String password, Integer loginStatus, String failureReason) {
        try {
            LoginLogDO log = new LoginLogDO();
            log.setUserId(userId);
            log.setUsername(username);
            log.setLoginTime(LocalDateTime.now());
            log.setLoginStatus(loginStatus);
            log.setFailureReason(failureReason);
            log.setCreatedAt(LocalDateTime.now());

            loginLogMapper.insert(log);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(LoginServiceImpl.class)
                    .error("记录登录日志异常 - username: {}", username, e);
        }
    }

    /**
     * 更新登出时间
     *
     * @param userId 用户ID
     */
    private void updateLogoutTime(Integer userId) {
        try {
            // 查询最新的登录日志记录
            LambdaQueryWrapper<LoginLogDO> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LoginLogDO::getUserId, userId)
                    .eq(LoginLogDO::getLoginStatus, 1)
                    .isNull(LoginLogDO::getLogoutTime)
                    .orderByDesc(LoginLogDO::getLoginTime)
                    .last("LIMIT 1");

            List<LoginLogDO> logs = loginLogMapper.selectList(wrapper);
            if (!logs.isEmpty()) {
                LoginLogDO log = logs.get(0);
                log.setLogoutTime(LocalDateTime.now());
                loginLogMapper.updateById(log);
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(LoginServiceImpl.class)
                    .error("更新登出时间异常 - userId: {}", userId, e);
        }
    }
}
