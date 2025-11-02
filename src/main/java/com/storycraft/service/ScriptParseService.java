package com.storycraft.service;

/**
 * 剧本解析服务接口
 * 负责解析AI生成的剧本并保存到数据库
 *
 * @author szzj
 * @date 2025/01/03
 */
public interface ScriptParseService {

    /**
     * 解析剧本内容并保存到数据库
     * 剧集会在解析过程中自动创建
     *
     * @param seriesId 系列ID
     * @param scriptContent 剧本文本内容
     * @throws RuntimeException 解析失败时抛出异常
     */
    void parseAndSave(Long seriesId, String scriptContent);
}
