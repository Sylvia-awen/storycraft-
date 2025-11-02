package com.storycraft.llm.parser;

import com.alibaba.fastjson2.JSON;
import com.storycraft.domain.SubtitleContentDO;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 台词/字幕解析器
 * 只负责解析台词和字幕信息
 *
 * @author szzj
 * @date 2025/10/11
 */
@Slf4j
public class SubtitleParser {

    /**
     * 场景语言正则: 【场景语言】【00:00-00:05】内容
     */
    private static final Pattern SCENE_LANG_PATTERN = Pattern.compile("【场景语言】【(.*?)】(.*)");

    /**
     * 台词正则: 【台词】【00:05-00:09】角色：对话内容
     */
    private static final Pattern DIALOGUE_PATTERN = Pattern.compile("【台词】【(.*?)】(.*)");

    /**
     * 场景正则: 用于识别场景分界
     */
    private static final Pattern SCENE_PATTERN = Pattern.compile("【场景】\\[(.*?)\\]");

    /**
     * 解析剧本中的所有字幕/台词
     *
     * @param scriptContent 剧本文本
     * @return 字幕DO列表
     */
    public static List<SubtitleContentDO> parse(String scriptContent) {
        log.info("========== SubtitleParser 开始解析字幕/台词 ==========");
        log.info("剧本文本长度: {} 字符", scriptContent != null ? scriptContent.length() : 0);

        List<SubtitleContentDO> subtitles = new ArrayList<>();

        if (scriptContent == null || scriptContent.isBlank()) {
            log.error("剧本文本为空,无法解析字幕");
            return subtitles;
        }

        String[] lines = scriptContent.split("\n");
        int currentSceneIndex = -1;
        int subtitleCount = 0;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }

            // 检测场景分界
            Matcher sceneMatcher = SCENE_PATTERN.matcher(line);
            if (sceneMatcher.find()) {
                currentSceneIndex++;
                log.debug("检测到场景 #{}: {}", currentSceneIndex + 1, sceneMatcher.group(1));
                continue;
            }

            // 解析场景语言
            Matcher sceneLangMatcher = SCENE_LANG_PATTERN.matcher(line);
            if (sceneLangMatcher.find()) {
                String timeRange = sceneLangMatcher.group(1).trim();
                String content = sceneLangMatcher.group(2).trim();

                SubtitleContentDO subtitle = createSubtitle(timeRange, content, 1); // scriptType=1(场景语言)
                if (subtitle != null) {
                    subtitles.add(subtitle);
                    subtitleCount++;
                    log.info("✅ 解析到场景语言 #{}: {} | {}", subtitleCount, timeRange,
                            content.length() > 30 ? content.substring(0, 30) + "..." : content);
                    log.debug("字幕DO JSON: {}", JSON.toJSONString(subtitle));
                }
                continue;
            }

            // 解析台词
            Matcher dialogueMatcher = DIALOGUE_PATTERN.matcher(line);
            if (dialogueMatcher.find()) {
                String timeRange = dialogueMatcher.group(1).trim();
                String content = dialogueMatcher.group(2).trim();

                SubtitleContentDO subtitle = createSubtitle(timeRange, content, 2); // scriptType=2(对话)
                if (subtitle != null) {
                    subtitles.add(subtitle);
                    subtitleCount++;
                    log.info("✅ 解析到台词 #{}: {} | {}", subtitleCount, timeRange,
                            content.length() > 30 ? content.substring(0, 30) + "..." : content);
                    log.debug("字幕DO JSON: {}", JSON.toJSONString(subtitle));
                }
                continue;
            }
        }

        if (subtitles.isEmpty()) {
            log.error("❌ 没有解析到任何字幕/台词! 请检查剧本格式是否包含【场景语言】或【台词】");
        } else {
            log.info("========== SubtitleParser 解析完成,共解析到 {} 条字幕/台词 ==========", subtitles.size());
            log.info("  - 场景语言: {} 条", subtitles.stream().filter(s -> s.getScriptType() == 1).count());
            log.info("  - 台词对话: {} 条", subtitles.stream().filter(s -> s.getScriptType() == 2).count());
        }

        return subtitles;
    }

    /**
     * 创建字幕DO对象
     *
     * @param timeRange 时间范围 (如: 00:00-00:05)
     * @param content 内容
     * @param scriptType 脚本类型 (1-场景语言, 2-对话)
     * @return 字幕DO
     */
    private static SubtitleContentDO createSubtitle(String timeRange, String content, int scriptType) {
        if (content == null || content.isBlank()) {
            log.warn("内容为空,跳过: {}", timeRange);
            return null;
        }

        String[] times = timeRange.split("-");
        if (times.length != 2) {
            log.warn("时间格式错误,跳过: {}", timeRange);
            return null;
        }

        // 将时间字符串转换为毫秒
        Long startTimeMs = parseTimeToMilliseconds(times[0].trim());
        Long endTimeMs = parseTimeToMilliseconds(times[1].trim());

        if (startTimeMs == null || endTimeMs == null) {
            log.warn("时间解析失败,跳过: {}", timeRange);
            return null;
        }

        SubtitleContentDO subtitle = new SubtitleContentDO();
        subtitle.setStartTime(startTimeMs);
        subtitle.setEndTime(endTimeMs);
        subtitle.setContent(content.trim());
        subtitle.setScriptType(scriptType);

        return subtitle;
    }

    /**
     * 将时间字符串转换为毫秒
     * 支持格式: MM:SS 或 HH:MM:SS 或 MM:SS.mmm 或 HH:MM:SS.mmm
     *
     * @param timeStr 时间字符串 (如: "00:05", "01:23", "00:05.500", "01:23:45.678")
     * @return 毫秒数，解析失败返回null
     */
    private static Long parseTimeToMilliseconds(String timeStr) {
        if (timeStr == null || timeStr.isBlank()) {
            return null;
        }

        try {
            // 分离毫秒部分
            String[] parts = timeStr.split("\\.");
            String timePart = parts[0]; // HH:MM:SS 或 MM:SS
            int milliseconds = 0;
            if (parts.length > 1) {
                // 解析毫秒部分 (支持 .5 或 .50 或 .500)
                String msStr = parts[1];
                if (msStr.length() == 1) {
                    milliseconds = Integer.parseInt(msStr) * 100; // .5 -> 500ms
                } else if (msStr.length() == 2) {
                    milliseconds = Integer.parseInt(msStr) * 10;  // .50 -> 500ms
                } else {
                    milliseconds = Integer.parseInt(msStr);       // .500 -> 500ms
                }
            }

            // 解析时分秒
            String[] timeComponents = timePart.split(":");
            int hours = 0;
            int minutes = 0;
            int seconds = 0;

            if (timeComponents.length == 2) {
                // MM:SS 格式
                minutes = Integer.parseInt(timeComponents[0]);
                seconds = Integer.parseInt(timeComponents[1]);
            } else if (timeComponents.length == 3) {
                // HH:MM:SS 格式
                hours = Integer.parseInt(timeComponents[0]);
                minutes = Integer.parseInt(timeComponents[1]);
                seconds = Integer.parseInt(timeComponents[2]);
            } else {
                log.warn("不支持的时间格式: {}", timeStr);
                return null;
            }

            // 转换为毫秒
            long totalMilliseconds = (long) hours * 3600000
                    + (long) minutes * 60000
                    + (long) seconds * 1000
                    + milliseconds;

            return totalMilliseconds;
        } catch (NumberFormatException e) {
            log.warn("时间解析失败: {}, 错误: {}", timeStr, e.getMessage());
            return null;
        }
    }
}
