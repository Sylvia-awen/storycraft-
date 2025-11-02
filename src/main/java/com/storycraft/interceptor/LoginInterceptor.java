package com.storycraft.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storycraft.common.Result;
import com.storycraft.common.UnauthorizedException;
import com.storycraft.service.LoginService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 登录拦截器
 * 验证用户是否已登录，未登录的请求返回401错误
 *
 * @author szzj
 * @date 2025-10-30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private final LoginService loginService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 无需登录验证的请求路径
     */
    private static final Set<String> WHITELIST_PATHS = new HashSet<>(Arrays.asList(
            "/storyai/user/login",
            "/storyai/user/register",
            "/storyai/file/download",
            "/health",
            "/actuator"
    ));

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestUri = request.getRequestURI();
        String method = request.getMethod();

        log.debug("请求拦截 - method: {}, uri: {}", method, requestUri);

        // 检查是否在白名单中
        if (isWhitelistPath(requestUri)) {
            log.debug("白名单请求，允许通过 - uri: {}", requestUri);
            return true;
        }

        // 获取会话和用户ID
        HttpSession session = request.getSession(false);
        if (session == null) {
            log.warn("请求被拦截: 无有效会话 - uri: {}", requestUri);
            sendUnauthorizedResponse(response, "用户未登录");
            return false;
        }

        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            log.warn("请求被拦截: 用户ID不存在 - uri: {}", requestUri);
            sendUnauthorizedResponse(response, "用户未登录");
            return false;
        }

        // 检查用户是否在线
        if (!loginService.isUserOnline(userId)) {
            log.warn("请求被拦截: 用户已离线 - userId: {}, uri: {}", userId, requestUri);
            sendUnauthorizedResponse(response, "登录已过期，请重新登录");
            return false;
        }

        // 更新用户心跳
        loginService.updateUserHeartbeat(userId);

        // 将用户ID存储在请求属性中，便于后续使用
        request.setAttribute("userId", userId);
        log.debug("用户验证通过 - userId: {}, uri: {}", userId, requestUri);

        return true;
    }

    /**
     * 检查请求路径是否在白名单中
     *
     * @param path 请求路径
     * @return 是否在白名单中
     */
    private boolean isWhitelistPath(String path) {
        for (String whitelistPath : WHITELIST_PATHS) {
            if (path.startsWith(whitelistPath)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 发送未授权的响应
     *
     * @param response HTTP响应
     * @param message 错误消息
     */
    private void sendUnauthorizedResponse(HttpServletResponse response, String message) {
        try {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");

            Result<Void> result = Result.fail(401, message);
            String jsonResponse = objectMapper.writeValueAsString(result);

            response.getWriter().write(jsonResponse);
            response.getWriter().flush();
        } catch (IOException e) {
            log.error("发送未授权响应异常", e);
        }
    }
}
