package com.storycraft.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 台词文本处理工具类测试
 *
 * @author szzj
 * @date 2025-10-13
 */
class DialogueTextUtilsTest {

    @Test
    void testRemoveRolePrefix_WithChineseColon() {
        // 测试中文冒号
        String input = "陆明远：这《山海经注》残卷，终是让我寻着了。";
        String expected = "这《山海经注》残卷，终是让我寻着了。";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testRemoveRolePrefix_WithEnglishColon() {
        // 测试英文冒号
        String input = "张三: 你好世界";
        String expected = "你好世界";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testRemoveRolePrefix_WithSpaceAfterColon() {
        // 测试冒号后有空格
        String input = "李四： 这是一段台词";
        String expected = "这是一段台词";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testRemoveRolePrefix_WithEnglishName() {
        // 测试英文角色名
        String input = "Character_A：Hello World";
        String expected = "Hello World";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testRemoveRolePrefix_WithMixedName() {
        // 测试混合字符角色名
        String input = "角色1：测试台词内容";
        String expected = "测试台词内容";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testRemoveRolePrefix_NoRolePrefix() {
        // 测试没有角色前缀的情况
        String input = "这是没有角色名的台词";
        String expected = "这是没有角色名的台词";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testRemoveRolePrefix_EmptyString() {
        // 测试空字符串
        String input = "";
        assertEquals("", DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testRemoveRolePrefix_NullString() {
        // 测试null
        assertNull(DialogueTextUtils.removeRolePrefix(null));
    }

    @Test
    void testRemoveRolePrefix_WithWhitespace() {
        // 测试前后有空格的情况
        String input = "  王五：这是台词  ";
        String expected = "这是台词";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testExtractRoleName_WithChineseColon() {
        // 测试提取角色名
        String input = "陆明远：这是台词";
        assertEquals("陆明远", DialogueTextUtils.extractRoleName(input));
    }

    @Test
    void testExtractRoleName_NoRolePrefix() {
        // 测试没有角色前缀
        String input = "这是没有角色名的台词";
        assertNull(DialogueTextUtils.extractRoleName(input));
    }

    @Test
    void testHasRolePrefix_True() {
        // 测试包含角色前缀
        assertTrue(DialogueTextUtils.hasRolePrefix("张三：你好"));
    }

    @Test
    void testHasRolePrefix_False() {
        // 测试不包含角色前缀
        assertFalse(DialogueTextUtils.hasRolePrefix("你好世界"));
    }

    @Test
    void testHasRolePrefix_Null() {
        // 测试null
        assertFalse(DialogueTextUtils.hasRolePrefix(null));
    }

    @Test
    void testHasRolePrefix_Empty() {
        // 测试空字符串
        assertFalse(DialogueTextUtils.hasRolePrefix(""));
    }

    @Test
    void testRemoveRolePrefix_MultipleColons() {
        // 测试台词内容中也包含冒号的情况
        String input = "陆明远：他说：这不可能！";
        String expected = "他说：这不可能！";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }

    @Test
    void testRemoveRolePrefix_WithParentheses() {
        // 测试角色名中包含括号的情况
        String input = "苏念雪（虚弱的）：公子...为何要唤我回来？";
        String expected = "公子...为何要唤我回来？";
        assertEquals(expected, DialogueTextUtils.removeRolePrefix(input));
    }
}
