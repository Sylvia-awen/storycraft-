package com.storycraft.llm.parser;

import com.alibaba.fastjson2.JSON;
import com.storycraft.domain.SceneDO;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 场景解析器
 * 只负责解析场景信息
 *
 * @author szzj
 * @date 2025/10/11
 */
@Slf4j
public class SceneParser {

    /**
     * 场景正则: 【场景】[1-1 场景名称]
     */
    private static final Pattern SCENE_PATTERN = Pattern.compile("【场景】\\[(.*?)\\]");

    /**
     * 剧集正则: 用于识别剧集分界
     */
    private static final Pattern EPISODE_PATTERN = Pattern.compile("【剧集】.*?【(.*?)】");

    /**
     * 解析剧本中的所有场景
     *
     * @param scriptContent 剧本文本
     * @return 场景DO列表
     */
    public static List<SceneDO> parse(String scriptContent) {
        log.info("========== SceneParser 开始解析场景 ==========");
        log.info("剧本文本长度: {} 字符", scriptContent != null ? scriptContent.length() : 0);

        List<SceneDO> scenes = new ArrayList<>();

        if (scriptContent == null || scriptContent.isBlank()) {
            log.error("剧本文本为空,无法解析场景");
            return scenes;
        }

        String[] lines = scriptContent.split("\n");
        int currentEpisodeNumber = 0;
        int sceneOrderInEpisode = 0;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }

            // 检查是否是新剧集(重置场景序号)
            Matcher episodeMatcher = EPISODE_PATTERN.matcher(line);
            if (episodeMatcher.find()) {
                currentEpisodeNumber++;
                sceneOrderInEpisode = 0;
                log.debug("检测到剧集 #{}", currentEpisodeNumber);
                // 不要continue,因为同一行可能包含场景标记
            }

            // 解析场景
            Matcher sceneMatcher = SCENE_PATTERN.matcher(line);
            if (sceneMatcher.find()) {
                sceneOrderInEpisode++;
                String sceneTitle = sceneMatcher.group(1).trim();

                SceneDO scene = new SceneDO();
                scene.setSceneTitle(sceneTitle);
                scene.setSceneOrder(sceneOrderInEpisode);

                scenes.add(scene);

                log.info("✅ 解析到场景 [剧集{}场景{}]: {}", currentEpisodeNumber, sceneOrderInEpisode, sceneTitle);
                log.debug("场景DO JSON: {}", JSON.toJSONString(scene));
            }
        }

        if (scenes.isEmpty()) {
            log.error("❌ 没有解析到任何场景! 请检查剧本格式是否包含【场景】[标题]");
        } else {
            log.info("========== SceneParser 解析完成,共解析到 {} 个场景 ==========", scenes.size());
        }

        return scenes;
    }

    /**
     * 解析指定剧集的场景
     *
     * @param scriptContent 剧本文本
     * @param episodeNumber 剧集编号(从1开始)
     * @return 该剧集的场景列表
     */
    public static List<SceneDO> parseForEpisode(String scriptContent, int episodeNumber) {
        log.info("========== SceneParser 解析剧集 {} 的场景 ==========", episodeNumber);

        List<SceneDO> allScenes = parse(scriptContent);

        // 根据剧集编号过滤场景
        // 这里需要根据剧本结构来分组,暂时返回所有场景
        // TODO: 实现按剧集分组的逻辑

        return allScenes;
    }
}
