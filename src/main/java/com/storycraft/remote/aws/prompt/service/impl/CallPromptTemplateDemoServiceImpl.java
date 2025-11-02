package com.storycraft.remote.aws.prompt.service.impl;

import cn.hutool.core.io.FileUtil;
import com.storycraft.remote.aws.prompt.service.CallPromptTemplateService;
import org.springframework.stereotype.Service;

/**
 * 呼叫提示模板服务 - Demo 实现（已禁用）
 * 使用 CallPromptTemplateServiceImpl 作为主实现
 *
 * @author liucanhui
 * @date 2025/10/02
 */
 @Service  // 已禁用，使用 CallPromptTemplateServiceImpl
public class CallPromptTemplateDemoServiceImpl implements CallPromptTemplateService {

    @Override
    public String getPromptTemplate(String token) {
        return FileUtil.readUtf8String("/root/app/demo.txt");
    }
}
