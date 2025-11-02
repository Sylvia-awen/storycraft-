package com.storycraft.llm.parser;

import com.alibaba.fastjson2.JSON;
import com.storycraft.domain.EpisodeDO;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 剧集解析器
 * 只负责解析剧集信息
 *
 * @author szzj
 * @date 2025/10/11
 */
@Slf4j
public class EpisodeParser {

    /**
     * 剧集正则: 【剧集】【第一集 标题】
     */
    private static final Pattern EPISODE_PATTERN = Pattern.compile("【剧集】.*?【(.*?)】");

    /**
     * 解析剧集列表
     *
     * @param scriptContent 剧本文本
     * @param seriesId 系列ID
     * @return 剧集DO列表
     */
    public static List<EpisodeDO> parse(String scriptContent, Long seriesId) {
        log.info("========== EpisodeParser 开始解析剧集 ==========");
        log.info("剧本文本长度: {} 字符", scriptContent != null ? scriptContent.length() : 0);
        log.info("剧本文本内容:\n{}", scriptContent);

        List<EpisodeDO> episodes = new ArrayList<>();

        if (scriptContent == null || scriptContent.isBlank()) {
            log.error("剧本文本为空,无法解析剧集");
            return episodes;
        }

        String[] lines = scriptContent.split("\n");
        int episodeNumber = 0;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }

            Matcher matcher = EPISODE_PATTERN.matcher(line);
            if (matcher.find()) {
                episodeNumber++;
                String episodeTitle = matcher.group(1).trim();

                EpisodeDO episode = new EpisodeDO();
                episode.setSeriesId(seriesId);
                episode.setEpisodeNumber(episodeNumber);
                episode.setEpisodeTitle(episodeTitle);

                episodes.add(episode);

                log.info("✅ 解析到剧集 #{}: {}", episodeNumber, episodeTitle);
                log.debug("剧集DO JSON: {}", JSON.toJSONString(episode));
            }
        }

        if (episodes.isEmpty()) {
            log.error("❌ 没有解析到任何剧集! 请检查剧本格式是否包含【剧集】【标题】");
        } else {
            log.info("========== EpisodeParser 解析完成,共解析到 {} 个剧集 ==========", episodes.size());
        }

        return episodes;
    }
}
