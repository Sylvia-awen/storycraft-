package com.storycraft.web.dto.login;

import lombok.Data;

/**
 * 登录响应
 *
 * @author szzj
 * @date 2025-10-30
 */
@Data
public class LoginResp {

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 登录时间
     */
    private String loginTime;

    /**
     * 消息
     */
    private String message;
}
