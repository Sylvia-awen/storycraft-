package com.storycraft.web.dto.login;

import lombok.Data;

/**
 * 注册请求
 *
 * @author szzj
 * @date 2025-11-01
 */
@Data
public class RegisterReq {

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private String password;
}
