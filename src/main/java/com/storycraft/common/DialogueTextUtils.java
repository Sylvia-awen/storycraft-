package com.storycraft.common;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 台词文本处理工具类
 * 提供台词文本的解析和处理功能
 *
 * @author szzj
 * @date 2025-10-13
 */
@Slf4j
public class DialogueTextUtils {

    /**
     * 角色名称前缀模式：匹配 "角色名：" 格式
     * 支持中文、英文、数字、下划线、括号等字符作为角色名
     * 例如：陆明远：、张三：、Character_A：、苏念雪（虚弱的）：
     */
    private static final Pattern ROLE_PREFIX_PATTERN = Pattern.compile("^([\\u4e00-\\u9fa5a-zA-Z0-9_\\s()（）]+)[：:]\\s*");

    /**
     * 去除台词文本中的角色名称前缀
     *
     * 示例：
     * - 输入："陆明远：这《山海经注》残卷，终是让我寻着了。"
     * - 输出："这《山海经注》残卷，终是让我寻着了。"
     *
     * @param dialogueText 原始台词文本
     * @return 去除角色名称后的台词文本
     */
    public static String removeRolePrefix(String dialogueText) {
        if (dialogueText == null || dialogueText.trim().isEmpty()) {
            return dialogueText;
        }

        String trimmed = dialogueText.trim();
        Matcher matcher = ROLE_PREFIX_PATTERN.matcher(trimmed);

        if (matcher.find()) {
            String roleName = matcher.group(1);
            String textWithoutRole = matcher.replaceFirst("").trim();
            log.debug("去除角色名称前缀 - 角色: {}, 原文本: {}, 处理后: {}",
                    roleName, dialogueText, textWithoutRole);
            return textWithoutRole;
        }

        // 没有匹配到角色前缀，返回原文本
        return trimmed;
    }

    /**
     * 提取台词文本中的角色名称
     *
     * @param dialogueText 原始台词文本
     * @return 角色名称，如果没有角色前缀则返回 null
     */
    public static String extractRoleName(String dialogueText) {
        if (dialogueText == null || dialogueText.trim().isEmpty()) {
            return null;
        }

        String trimmed = dialogueText.trim();
        Matcher matcher = ROLE_PREFIX_PATTERN.matcher(trimmed);

        if (matcher.find()) {
            return matcher.group(1).trim();
        }

        return null;
    }

    /**
     * 判断台词文本是否包含角色名称前缀
     *
     * @param dialogueText 台词文本
     * @return 如果包含角色前缀返回 true，否则返回 false
     */
    public static boolean hasRolePrefix(String dialogueText) {
        if (dialogueText == null || dialogueText.trim().isEmpty()) {
            return false;
        }

        return ROLE_PREFIX_PATTERN.matcher(dialogueText.trim()).find();
    }
}
