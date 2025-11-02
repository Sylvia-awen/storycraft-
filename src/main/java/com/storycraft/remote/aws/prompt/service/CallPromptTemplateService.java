package com.storycraft.remote.aws.prompt.service;

/**
 * 呼叫提示模板服务
 *
 * @author liucanhui
 * @date 2025/10/02
 */
public interface CallPromptTemplateService {
    /**
     * 获取提示模板
     *
     * @param token Prompt Manager Token
     * @return {@link String }
     */
    String getPromptTemplate(String token);
}
