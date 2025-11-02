package com.storycraft.llm.parser;

import com.storycraft.domain.SceneDO;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 测试真实AI生成的剧本格式(剧集和场景在同一行)
 *
 * @author szzj
 * @date 2025/10/11
 */
@Slf4j
public class SceneParserRealFormatTest {

    /**
     * 真实的AI生成格式: 【剧集】【xxx】 【场景】[xxx]
     */
    private static final String REAL_AI_SCRIPT = """
            【剧集】【第一集 血夜真相】 【场景】[1-1 殡仪馆夜]
            【场景语言】【00:00-00:05】殡仪馆烛火摇曳，江家众人围棺强挤泪水。
            【台词】【00:05-00:09】金美艳：你说这孩子好好的，怎么就自杀了呢？

            【剧集】【第一集 重逢危局】 【场景】[1-2 校园午后]
            【场景语言】【00:32-00:36】校园草坪阳光刺眼，高年级生围成半圈。
            【台词】【00:36-00:40】叶俊良：清芷，你要跟我表白吗？

            【剧集】【第二集 暗夜交锋】 【场景】[2-1 楚宅密室]
            【场景语言】【00:00-00:05】密室幽暗，楚辰安指尖轻叩桌面，审视江清芷。
            【台词】【00:05-00:09】楚辰安：你说重生？我凭什么信你。
            """;

    @Test
    public void testRealAIFormatParsing() {
        log.info("========== 测试真实AI格式解析 ==========");

        List<SceneDO> scenes = SceneParser.parse(REAL_AI_SCRIPT);

        assertNotNull(scenes, "场景列表不应为null");
        assertEquals(3, scenes.size(), "应该解析出3个场景");

        // 验证第一个场景
        SceneDO scene1 = scenes.get(0);
        assertEquals("1-1 殡仪馆夜", scene1.getSceneTitle());
        assertEquals(1, scene1.getSceneOrder(), "第一个剧集的第一个场景");

        // 验证第二个场景
        SceneDO scene2 = scenes.get(1);
        assertEquals("1-2 校园午后", scene2.getSceneTitle());
        assertEquals(1, scene2.getSceneOrder(), "第二个剧集重置序号为1");

        // 验证第三个场景
        SceneDO scene3 = scenes.get(2);
        assertEquals("2-1 楚宅密室", scene3.getSceneTitle());
        assertEquals(1, scene3.getSceneOrder(), "第三个剧集重置序号为1");

        log.info("✅ 真实AI格式解析测试通过");
    }
}
