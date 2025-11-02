package com.storycraft.llm;

import com.storycraft.llm.util.ScriptParser;
import org.junit.jupiter.api.Test;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ScriptParserTest {

    @Test
    public void testParse() {
        String scriptContent = "【剧集】【第一集 梅林初遇】\n" +
                "【场景】[1-1 汴京郊外梅林]\n" +
                "\n" +
                "【场景语言】【00:00-00:05】初春梅林落英缤纷，村姑阿沅挎着竹篮俯身采药。\n" +
                "\n" +
                "【台词】【00:05-00:09】阿沅：这株三七品相真好，定能卖个好价钱。\n" +
                "\n" +
                "【场景语言】【00:09-00:13】马蹄声骤响，惊起林间飞鸟。黑衣刺客持刀追砍锦袍公子。\n" +
                "\n" +
                "【场景语言】【00:13-00:17】赵宸肩部中箭踉跄倒地，袖中龙纹玉佩滚落草间。\n" +
                "\n" +
                "【台词】【00:17-00:21】刺客首领：取他首级者赏千金！\n" +
                "\n" +
                "【场景】[1-2 农家草屋]\n" +
                "\n" +
                "【场景语言】【00:40-00:44】油灯昏黄，阿沅用捣碎的金疮药敷在赵宸伤口。\n" +
                "\n" +
                "【台词】【00:44-00:48】赵宸：这包扎手法...姑娘莫非是医官后人？\n";

        ScriptParser.ParseResult result = ScriptParser.parse(scriptContent, 1L);

        log.info("解析结果:");
        log.info("剧集数量: {}", result.getEpisodes().size());

        if (result.getEpisodes().isEmpty()) {
            log.error("解析失败,没有剧集!");
            return;
        }

        for (ScriptParser.EpisodeWithScenes episode : result.getEpisodes()) {
            log.info("剧集: {}", episode.getEpisode().getEpisodeTitle());
            log.info("  场景数量: {}", episode.getScenes().size());

            for (ScriptParser.SceneWithContent scene : episode.getScenes()) {
                log.info("    场景: {}", scene.getScene().getSceneTitle());
                log.info("      字幕数量: {}", scene.getContents().size());

                for (var content : scene.getContents()) {
                    log.info("        字幕: {} - {} | {}",
                            content.getStartTime(),
                            content.getEndTime(),
                            content.getContent());
                }
            }
        }
    }
}
