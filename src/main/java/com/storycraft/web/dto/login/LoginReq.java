package com.storycraft.web.dto.login;

import lombok.Data;

/**
 * 登录请求
 *
 * @author szzj
 * @date 2025-10-30
 */
@Data
public class LoginReq {

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private String password;
}
