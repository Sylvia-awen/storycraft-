package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.domain.UserDO;
import com.storycraft.mapper.UserMapper;
import com.storycraft.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户服务实现
 *
 * @author szzj
 * @date 2025-10-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    @Override
    public UserDO getUserByUsername(String username) {
        try {
            UserDO user = userMapper.selectByUsername(username);
            if (user != null) {
                log.debug("获取用户成功 - username: {}, userId: {}", username, user.getId());
            } else {
                log.debug("用户不存在 - username: {}", username);
            }
            return user;
        } catch (Exception e) {
            log.error("获取用户失败 - username: {}", username, e);
            return null;
        }
    }

    @Override
    public UserDO getUserById(Integer userId) {
        try {
            UserDO user = userMapper.selectById(userId);
            if (user != null) {
                log.debug("获取用户成功 - userId: {}, username: {}", userId, user.getUsername());
            } else {
                log.debug("用户不存在 - userId: {}", userId);
            }
            return user;
        } catch (Exception e) {
            log.error("获取用户失败 - userId: {}", userId, e);
            return null;
        }
    }

    @Override
    public void updateOnlineStatus(Integer userId, Integer onlineStatus) {
        try {
            UserDO user = new UserDO();
            user.setId(userId);
            user.setOnlineStatus(onlineStatus);
            user.setHeartbeatTime(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());

            userMapper.updateById(user);
            log.info("更新用户在线状态成功 - userId: {}, onlineStatus: {}", userId, onlineStatus);
        } catch (Exception e) {
            log.error("更新用户在线状态失败 - userId: {}, onlineStatus: {}", userId, onlineStatus, e);
        }
    }

    @Override
    public boolean register(String username, String password) {
        try {
            // 检查用户名是否已存在
            UserDO existingUser = getUserByUsername(username);
            if (existingUser != null) {
                log.warn("注册失败 - 用户名已存在: {}", username);
                return false;
            }

            // 创建新用户
            UserDO user = new UserDO();
            user.setUsername(username);
            user.setPassword(password);
            user.setPoints(0);
            user.setOnlineStatus(0);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());

            // 插入用户
            int result = userMapper.insert(user);
            if (result > 0) {
                log.info("用户注册成功 - username: {}", username);
                return true;
            } else {
                log.warn("注册失败 - 插入用户失败: {}", username);
                return false;
            }
        } catch (Exception e) {
            log.error("注册失败 - username: {}", username, e);
            return false;
        }
    }
}
