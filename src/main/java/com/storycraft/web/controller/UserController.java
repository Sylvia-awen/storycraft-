package com.storycraft.web.controller;

import com.storycraft.common.Result;
import com.storycraft.common.UnauthorizedException;
import com.storycraft.service.LoginService;
import com.storycraft.service.UserService;
import com.storycraft.web.dto.login.LoginReq;
import com.storycraft.web.dto.login.LoginResp;
import com.storycraft.web.dto.login.RegisterReq;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 用户登录控制器
 *
 * @author szzj
 * @date 2025-10-30
 */
@Slf4j
@RestController
@RequestMapping()
@RequiredArgsConstructor
public class UserController {

    private final LoginService loginService;
    private final UserService userService;

    /**
     * 用户登录
     *
     * @param req 登录请求
     * @param session HTTP会话
     * @return 登录响应
     */
    @PostMapping("/storyai/user/login")
    public Result<LoginResp> login(@RequestBody @Validated LoginReq req, HttpSession session) {
        log.info("用户登录请求 - username: {}", req.getUsername());

        try {
            // 验证用户凭证
            Integer userId = loginService.login(req.getUsername(), req.getPassword());
            if (userId == null) {
                log.warn("登录失败 - username: {}", req.getUsername());
                return Result.fail(401, "用户名或密码错误");
            }

            // 将用户ID存储在会话中
            session.setAttribute("userId", userId);
            session.setAttribute("username", req.getUsername());
            session.setAttribute("loginTime", LocalDateTime.now());

            // 构建响应
            LoginResp resp = new LoginResp();
            resp.setUserId(userId);
            resp.setUsername(req.getUsername());
            resp.setLoginTime(LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME));
            resp.setMessage("登录成功");

            log.info("用户登录成功 - userId: {}, username: {}", userId, req.getUsername());
            return Result.success(resp);

        } catch (Exception e) {
            log.error("登录处理异常 - username: {}", req.getUsername(), e);
            return Result.fail(500, "登录失败: " + e.getMessage());
        }
    }

    /**
     * 用户登出
     *
     * @param session HTTP会话
     * @return 登出结果
     */
    @PostMapping("/storyai/user/logout")
    public Result<Void> logout(HttpSession session) {
        try {
            // 从会话中获取用户ID
            Integer userId = (Integer) session.getAttribute("userId");
            if (userId == null) {
                log.warn("登出失败: 用户未登录");
                throw UnauthorizedException.notLogin();
            }

            // 调用登出服务
            loginService.logout(userId);

            // 清空会话
            session.invalidate();

            log.info("用户登出成功 - userId: {}", userId);
            return Result.success(null);

        } catch (UnauthorizedException e) {
            log.warn("登出异常 - {}", e.getMessage());
            return Result.fail(401, e.getMessage());
        } catch (Exception e) {
            log.error("登出处理异常", e);
            return Result.fail(500, "登出失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有在线用户列表
     *
     * @return 在线用户列表
     */
    @GetMapping("/storyai/user/online")
    public Result<List<Map<String, Object>>> getOnlineUsers() {
        try {
            log.info("获取在线用户列表");
            List<Map<String, Object>> onlineUsers = loginService.getOnlineUsers();
            log.info("获取在线用户列表成功 - 总数: {}", onlineUsers.size());
            return Result.success(onlineUsers);
        } catch (Exception e) {
            log.error("获取在线用户列表失败", e);
            return Result.fail(500, "获取在线用户列表失败: " + e.getMessage());
        }
    }

    /**
     * 检查用户是否在线
     *
     * @param userId 用户ID
     * @return 是否在线
     */
    @GetMapping("/storyai/user/check-online")
    public Result<Map<String, Object>> checkUserOnline(@RequestParam("userId") Integer userId) {
        try {
            log.info("检查用户在线状态 - userId: {}", userId);
            boolean isOnline = loginService.isUserOnline(userId);

            Map<String, Object> result = Map.of(
                    "userId", userId,
                    "isOnline", isOnline
            );

            return Result.success(result);
        } catch (Exception e) {
            log.error("检查用户在线状态失败 - userId: {}", userId, e);
            return Result.fail(500, "检查用户在线状态失败: " + e.getMessage());
        }
    }

    /**
     * 更新用户心跳
     *
     * @param userId 用户ID
     * @return 更新结果
     */
    @PostMapping("/storyai/user/heartbeat")
    public Result<Void> updateHeartbeat(@RequestParam("userId") Integer userId) {
        try {
            loginService.updateUserHeartbeat(userId);
            log.debug("更新用户心跳 - userId: {}", userId);
            return Result.success(null);
        } catch (Exception e) {
            log.error("更新用户心跳失败 - userId: {}", userId, e);
            return Result.fail(500, "更新用户心跳失败: " + e.getMessage());
        }
    }

    /**
     * 用户注册
     *
     * @param req 注册请求
     * @return 注册结果
     */
    @PostMapping("/storyai/user/register")
    public Result<Void> register(@RequestBody @Validated RegisterReq req) {
        log.info("用户注册请求 - username: {}", req.getUsername());

        try {
            boolean success = userService.register(req.getUsername(), req.getPassword());
            if (success) {
                log.info("用户注册成功 - username: {}", req.getUsername());
                return Result.success(null);
            } else {
                log.warn("注册失败 - 用户名已存在: {}", req.getUsername());
                return Result.fail(400, "用户名已存在");
            }
        } catch (Exception e) {
            log.error("注册处理异常 - username: {}", req.getUsername(), e);
            return Result.fail(500, "注册失败: " + e.getMessage());
        }
    }
}
