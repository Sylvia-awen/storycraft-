package com.storycraft.llm.util;

import cn.hutool.core.io.FileUtil;
import com.alibaba.fastjson2.JSON;
import com.storycraft.domain.EpisodeDO;
import com.storycraft.domain.SubtitleContentDO;
import com.storycraft.domain.SceneDO;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 剧本解析工具类
 * 优化版：
 * - 使用正则提取剧集、场景、时间、内容
 * - 拆分子逻辑，结构更清晰
 * - 统一日志与空行处理
 *
 * @author szzj
 * @date 2025/10/07
 */
@Slf4j
public class ScriptParser {

    // === 正则模式 ===
    private static final Pattern EPISODE_PATTERN = Pattern.compile("【剧集】.*?【(.*?)】");
    private static final Pattern SCENE_PATTERN = Pattern.compile("【场景】\\[(.*?)\\]");
    private static final Pattern TIMERANGE_PATTERN = Pattern.compile("【(\\d{2}:\\d{2}-\\d{2}:\\d{2})】");
    private static final Pattern SCENE_LANG_PATTERN = Pattern.compile("【场景语言】【(.*?)】(.*)");
    private static final Pattern DIALOGUE_PATTERN = Pattern.compile("【台词】【(.*?)】(.*)");
    private static final Pattern OS_PATTERN = Pattern.compile("内心OS】【(.*?)】(.*)");
    private static final Pattern SUBTITLE_PATTERN = Pattern.compile("【字幕】(.*)");


    public static void main(String[] args) {
        ParseResult parse = parse(FileUtil.readUtf8String("demo.txt"), 1L);
        System.out.println(JSON.toJSONString(parse));
    }



    /**
     * 解析剧本文本
     */
    public static ParseResult parse(String scriptText, Long seriesId) {
        if (scriptText == null || scriptText.isBlank()) {
            log.warn("空剧本文本，直接返回空结果");
            return new ParseResult(Collections.emptyList());
        }

        log.info("========== ScriptParser.parse 开始解析 ==========");
        String[] lines = scriptText.split("\n");

        List<EpisodeWithScenes> episodeList = new ArrayList<>();
        EpisodeWithScenes currentEpisode = null;
        SceneWithContent currentScene = null;
        String currentTime = null;
        String pendingType = null;

        int lineNo = 0;
        for (String rawLine : lines) {
            lineNo++;
            String line = normalizeLine(rawLine);
            if (line.isEmpty()) continue;

            // 1. 剧集标题
            Matcher m = EPISODE_PATTERN.matcher(line);
            if (m.find()) {
                currentEpisode = newEpisode(seriesId, m.group(1), episodeList.size() + 1);
                episodeList.add(currentEpisode);
                currentScene = null;
                log.debug("剧集 {} 创建成功: {}", episodeList.size(), m.group(1));
                continue;
            }

            // 2. 场景标题
            m = SCENE_PATTERN.matcher(line);
            if (m.find()) {
                if (currentEpisode == null) {
                    log.warn("第 {} 行: 场景 [{}] 没有所属剧集,跳过", lineNo, m.group(1));
                    continue;
                }
                currentScene = newScene(currentEpisode, m.group(1));
                log.debug("  场景创建成功: {}", m.group(1));
                currentTime = null;
                continue;
            }

            // 3. 时间段独立行
            m = TIMERANGE_PATTERN.matcher(line);
            if (m.matches()) {
                currentTime = m.group(1);
                continue;
            }

            // 4. 场景语言
            m = SCENE_LANG_PATTERN.matcher(line);
            if (m.find() && currentScene != null) {
                handleContent(currentScene, m.group(1), m.group(2), "scene", lineNo);
                pendingType = m.group(2).isBlank() ? "scene" : null;
                currentTime = m.group(1);
                continue;
            }

            // 5. 台词
            m = DIALOGUE_PATTERN.matcher(line);
            if (m.find() && currentScene != null) {
                handleContent(currentScene, m.group(1), m.group(2), "dialogue", lineNo);
                pendingType = m.group(2).isBlank() ? "dialogue" : null;
                currentTime = m.group(1);
                continue;
            }

            // 6. 字幕
            m = SUBTITLE_PATTERN.matcher(line);
            if (m.find() && currentScene != null && currentTime != null) {
                addSceneContent(currentScene, currentTime, m.group(1), 0);
                continue;
            }

            // 7. 内心OS
            m = OS_PATTERN.matcher(line);
            if (m.find() && currentScene != null) {
                addSceneContent(currentScene, m.group(1), m.group(2), 1);
                continue;
            }

            // 8. 待定内容行（上一行场景语言或台词内容）
            if (pendingType != null && currentScene != null && currentTime != null) {
                addSceneContent(currentScene, currentTime, line, "scene".equals(pendingType) ? 0 : 1);
                pendingType = null;
            }
        }

        log.info("解析完成，共 {} 个剧集", episodeList.size());
        for (int i = 0; i < episodeList.size(); i++) {
            EpisodeWithScenes ep = episodeList.get(i);
            log.info("  剧集{}: {}, 场景数: {}", i + 1, ep.getEpisode().getEpisodeTitle(),
                    ep.getScenes() != null ? ep.getScenes().size() : 0);
        }
        return new ParseResult(episodeList);
    }

    // === 辅助方法 ===

    private static String normalizeLine(String line) {
        if (line == null) return "";
        line = line.trim().replaceAll("^\\*+", "").trim();
        if (line.isEmpty()
                || line.contains("（第")
                || line.contains("完）")
                || line.contains("---")
                || line.startsWith("好的")
                || line.startsWith("这是")
                || line.contains("参考结构")) {
            return "";
        }
        return line;
    }

    private static EpisodeWithScenes newEpisode(Long seriesId, String title, int number) {
        EpisodeDO e = new EpisodeDO();
        e.setSeriesId(seriesId);
        e.setEpisodeNumber(number);
        e.setEpisodeTitle(title);

        EpisodeWithScenes ep = new EpisodeWithScenes();
        ep.setEpisode(e);
        ep.setScenes(new ArrayList<>());
        return ep;
    }

    private static SceneWithContent newScene(EpisodeWithScenes episode, String title) {
        SceneDO s = new SceneDO();
        s.setSceneTitle(title);
        s.setSceneOrder(episode.getScenes().size() + 1);

        SceneWithContent sc = new SceneWithContent();
        sc.setScene(s);
        sc.setContents(new ArrayList<>());
        episode.getScenes().add(sc);
        return sc;
    }

    private static void handleContent(SceneWithContent scene, String timeRange, String content, String type, int lineNo) {
        if (content.isBlank()) {
            log.debug("第 {} 行: {} 内容在下一行, 时间={}", lineNo, type, timeRange);
        } else {
            addSceneContent(scene, timeRange, content, "scene".equals(type) ? 0 : 1);
        }
    }

    private static void addSceneContent(SceneWithContent scene, String timeRange, String content, int type) {
        if (content == null || content.isBlank()) return;

        String[] times = timeRange.split("-");
        SubtitleContentDO c = new SubtitleContentDO();
        // type 0->scriptType 1(场景语言), type 1->scriptType 2(对话)
        c.setScriptType(type == 0 ? 1 : 2);
        // 将时间字符串转换为毫秒
        c.setStartTime(times.length > 0 ? parseTimeStringToMilliseconds(times[0].trim()) : null);
        c.setEndTime(times.length > 1 ? parseTimeStringToMilliseconds(times[1].trim()) : null);
        c.setContent(content.trim());

        scene.getContents().add(c);
    }

    /**
     * 将时间字符串转换为毫秒
     * 支持格式: MM:SS 或 HH:MM:SS
     */
    private static Long parseTimeStringToMilliseconds(String timeStr) {
        if (timeStr == null || timeStr.isBlank()) {
            return null;
        }

        try {
            String[] parts = timeStr.split(":");
            int hours = 0;
            int minutes = 0;
            int seconds = 0;

            if (parts.length == 2) {
                // MM:SS 格式
                minutes = Integer.parseInt(parts[0].trim());
                seconds = Integer.parseInt(parts[1].trim());
            } else if (parts.length == 3) {
                // HH:MM:SS 格式
                hours = Integer.parseInt(parts[0].trim());
                minutes = Integer.parseInt(parts[1].trim());
                seconds = Integer.parseInt(parts[2].trim());
            } else {
                log.warn("不支持的时间格式: {}", timeStr);
                return null;
            }

            return (long) hours * 3600000 + (long) minutes * 60000 + (long) seconds * 1000;
        } catch (NumberFormatException e) {
            log.warn("时间解析失败: {}", timeStr, e);
            return null;
        }
    }

    // === 数据结构 ===

    @Data
    public static class ParseResult {
        private final List<EpisodeWithScenes> episodes;
    }

    @Data
    public static class EpisodeWithScenes {
        private EpisodeDO episode;
        private List<SceneWithContent> scenes;
    }

    @Data
    public static class SceneWithContent {
        private SceneDO scene;
        private List<SubtitleContentDO> contents;
    }
}
