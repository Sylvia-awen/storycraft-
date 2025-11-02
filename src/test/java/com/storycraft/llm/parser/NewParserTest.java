package com.storycraft.llm.parser;

import com.storycraft.domain.EpisodeDO;
import com.storycraft.domain.SceneDO;
import com.storycraft.domain.SubtitleContentDO;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 新解析器测试
 * 测试三个独立的解析器:EpisodeParser, SceneParser, SubtitleParser
 *
 * @author szzj
 * @date 2025/10/11
 */
@Slf4j
public class NewParserTest {

    private static final String TEST_SCRIPT = """
            【剧集】【第一集 梅林初遇】

            【场景】[1-1 汴京郊外梅林]
            【场景语言】【00:00-00:05】初春梅林落英缤纷,村姑阿沅挎着竹篮俯身采药。
            【台词】【00:05-00:09】阿沅:这株三七品相真好,定能卖个好价钱。
            【场景语言】【00:09-00:13】马蹄声骤响,惊起林间飞鸟。黑衣刺客持刀追砍锦袍公子。

            【场景】[1-2 农家草屋]
            【场景语言】【00:40-00:44】油灯昏黄,阿沅用捣碎的金疮药敷在赵宸伤口。
            【台词】【00:44-00:48】赵宸:这包扎手法...姑娘莫非是医官后人?
            """;

    @Test
    public void testEpisodeParser() {
        log.info("========== 测试 EpisodeParser ==========");

        List<EpisodeDO> episodes = EpisodeParser.parse(TEST_SCRIPT, 1L);

        assertNotNull(episodes, "剧集列表不应为null");
        assertEquals(1, episodes.size(), "应该解析出1个剧集");

        EpisodeDO episode = episodes.get(0);
        assertEquals("第一集 梅林初遇", episode.getEpisodeTitle(), "剧集标题应匹配");
        assertEquals(1, episode.getEpisodeNumber(), "剧集编号应为1");
        assertEquals(1L, episode.getSeriesId(), "系列ID应为1");

        log.info("✅ EpisodeParser 测试通过");
    }

    @Test
    public void testSceneParser() {
        log.info("========== 测试 SceneParser ==========");

        List<SceneDO> scenes = SceneParser.parse(TEST_SCRIPT);

        assertNotNull(scenes, "场景列表不应为null");
        assertEquals(2, scenes.size(), "应该解析出2个场景");

        SceneDO scene1 = scenes.get(0);
        assertEquals("1-1 汴京郊外梅林", scene1.getSceneTitle(), "场景1标题应匹配");
        assertEquals(1, scene1.getSceneOrder(), "场景1序号应为1");

        SceneDO scene2 = scenes.get(1);
        assertEquals("1-2 农家草屋", scene2.getSceneTitle(), "场景2标题应匹配");
        assertEquals(2, scene2.getSceneOrder(), "场景2序号应为2");

        log.info("✅ SceneParser 测试通过");
    }

    @Test
    public void testSubtitleParser() {
        log.info("========== 测试 SubtitleParser ==========");

        List<SubtitleContentDO> subtitles = SubtitleParser.parse(TEST_SCRIPT);

        assertNotNull(subtitles, "字幕列表不应为null");
        assertEquals(5, subtitles.size(), "应该解析出5条字幕");

        // 检查第一条场景语言
        SubtitleContentDO subtitle1 = subtitles.get(0);
        assertEquals("00:00", subtitle1.getStartTime(), "开始时间应匹配");
        assertEquals("00:05", subtitle1.getEndTime(), "结束时间应匹配");
        assertTrue(subtitle1.getContent().contains("初春梅林"), "内容应包含关键词");
        assertEquals(1, subtitle1.getScriptType(), "应为场景语言类型");

        // 检查第一条台词
        SubtitleContentDO subtitle2 = subtitles.get(1);
        assertEquals("00:05", subtitle2.getStartTime(), "开始时间应匹配");
        assertEquals("00:09", subtitle2.getEndTime(), "结束时间应匹配");
        assertTrue(subtitle2.getContent().contains("阿沅"), "内容应包含角色名");
        assertEquals(2, subtitle2.getScriptType(), "应为对话类型");

        log.info("✅ SubtitleParser 测试通过");
    }

    @Test
    public void testEmptyScriptReturnsEmptyLists() {
        log.info("========== 测试空剧本 ==========");

        String emptyScript = "";

        List<EpisodeDO> episodes = EpisodeParser.parse(emptyScript, 1L);
        List<SceneDO> scenes = SceneParser.parse(emptyScript);
        List<SubtitleContentDO> subtitles = SubtitleParser.parse(emptyScript);

        assertTrue(episodes.isEmpty(), "空剧本应返回空剧集列表");
        assertTrue(scenes.isEmpty(), "空剧本应返回空场景列表");
        assertTrue(subtitles.isEmpty(), "空剧本应返回空字幕列表");

        log.info("✅ 空剧本测试通过");
    }

    @Test
    public void testMultipleEpisodes() {
        log.info("========== 测试多剧集解析 ==========");

        String multiEpisodeScript = """
                【剧集】【第一集 梅林初遇】
                【场景】[1-1 汴京郊外梅林]
                【场景语言】【00:00-00:05】初春梅林落英缤纷。

                【剧集】【第二集 深夜密谋】
                【场景】[2-1 皇宫密室]
                【场景语言】【00:00-00:05】烛影摇曳,密室幽暗。
                """;

        List<EpisodeDO> episodes = EpisodeParser.parse(multiEpisodeScript, 1L);
        List<SceneDO> scenes = SceneParser.parse(multiEpisodeScript);

        assertEquals(2, episodes.size(), "应该解析出2个剧集");
        assertEquals("第一集 梅林初遇", episodes.get(0).getEpisodeTitle());
        assertEquals("第二集 深夜密谋", episodes.get(1).getEpisodeTitle());

        assertEquals(2, scenes.size(), "应该解析出2个场景");
        assertEquals(1, scenes.get(0).getSceneOrder(), "第一个场景序号应为1");
        assertEquals(1, scenes.get(1).getSceneOrder(), "第二个剧集的场景序号应重置为1");

        log.info("✅ 多剧集测试通过");
    }
}
