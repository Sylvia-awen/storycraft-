package com.storycraft.common;

import lombok.Getter;

/**
 * 未登录异常
 * 当用户未登录或登录已过期时抛出
 *
 * @author szzj
 * @date 2025-10-30
 */
@Getter
public class UnauthorizedException extends RuntimeException {

    /**
     * 错误码
     */
    private final String errorCode;

    /**
     * 错误消息
     */
    private final String message;

    /**
     * HTTP状态码
     */
    private final int statusCode;

    /**
     * 构造函数
     *
     * @param message 错误消息
     */
    public UnauthorizedException(String message) {
        super(message);
        this.errorCode = "UNAUTHORIZED";
        this.message = message;
        this.statusCode = 401;
    }

    /**
     * 构造函数（带自定义错误码）
     *
     * @param errorCode 错误码
     * @param message 错误消息
     */
    public UnauthorizedException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.message = message;
        this.statusCode = 401;
    }

    /**
     * 构造函数（带自定义错误码和状态码）
     *
     * @param errorCode 错误码
     * @param message 错误消息
     * @param statusCode HTTP状态码
     */
    public UnauthorizedException(String errorCode, String message, int statusCode) {
        super(message);
        this.errorCode = errorCode;
        this.message = message;
        this.statusCode = statusCode;
    }

    /**
     * 构造函数（带cause）
     *
     * @param message 错误消息
     * @param cause 原始异常
     */
    public UnauthorizedException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "UNAUTHORIZED";
        this.message = message;
        this.statusCode = 401;
    }

    /**
     * 创建未登录异常
     */
    public static UnauthorizedException notLogin() {
        return new UnauthorizedException("UNAUTHORIZED", "用户未登录");
    }

    /**
     * 创建登录已过期异常
     */
    public static UnauthorizedException loginExpired() {
        return new UnauthorizedException("LOGIN_EXPIRED", "登录已过期，请重新登录");
    }

    /**
     * 创建权限不足异常
     */
    public static UnauthorizedException forbidden() {
        return new UnauthorizedException("FORBIDDEN", "权限不足", 403);
    }
}
