package com.storycraft.service;

import com.storycraft.web.dto.chat.QueryChatHistoryReq;
import com.storycraft.web.dto.chat.QueryChatHistoryResp;

/**
 * 对话历史服务接口
 * 提供对话历史记录的统一管理
 *
 * @author szzj
 * @date 2025/10/11
 */
public interface ChatHistoryService {

    /**
     * 保存用户问题到对话历史
     *
     * @param userId    用户ID
     * @param chatScene 聊天场景 (SCRIPT/IMAGE/VIDEO/AUDIO/BGM)
     * @param content   问题内容
     * @param sceneId   场景ID
     */
    void saveUserQuestion(String userId, String chatScene, String content, Long sceneId);

    /**
     * 保存AI回答到对话历史
     *
     * @param userId    用户ID
     * @param chatScene 聊天场景 (SCRIPT/IMAGE/VIDEO/AUDIO/BGM)
     * @param content   回答内容
     */
    void saveAiAnswer(String userId, String chatScene, String content);

    /**
     * 保存AI回答到对话历史，并返回聊天记录ID
     *
     * @param userId    用户ID
     * @param sceneId   场景ID
     * @param chatScene 聊天场景 (SCRIPT/IMAGE/VIDEO/AUDIO/BGM)
     * @param content   回答内容
     * @return 聊天记录ID
     */
    Long saveAiAnswerAndReturnId(String userId, Long sceneId, String chatScene, String content);

    /**
     * 保存对话记录（通用方法）
     *
     * @param userId      用户ID
     * @param type        消息类型 (USER_QUESTION/AI_ANSWER)
     * @param messageType 消息格式 (TEXT/FILE)
     * @param chatScene   聊天场景 (SCRIPT/IMAGE/VIDEO/AUDIO/BGM)
     * @param content     消息内容
     */
    void saveChatHistory(String userId, String type, String messageType, String chatScene, String content);

    /**
     * 保存对话记录（支持文件列表）
     *
     * @param userId      用户ID
     * @param type        消息类型 (USER_QUESTION/AI_ANSWER)
     * @param messageType 消息格式 (TEXT/FILE)
     * @param chatScene   聊天场景 (SCRIPT/IMAGE/VIDEO/AUDIO/BGM)
     * @param content     消息内容
     * @param fileList    文件ID列表（JSON数组格式）
     */
    void saveChatHistory(String userId, String type, String messageType, String chatScene, String content, String fileList);

    /**
     * 保存对话记录（支持场景ID和文件列表）
     *
     * @param userId      用户ID
     * @param sceneId     场景ID
     * @param type        消息类型 (USER_QUESTION/AI_ANSWER)
     * @param messageType 消息格式 (TEXT/FILE)
     * @param chatScene   聊天场景 (SCRIPT/IMAGE/VIDEO/AUDIO/BGM)
     * @param content     消息内容
     * @param fileList    文件ID列表（JSON数组格式）
     */
    void saveChatHistory(String userId, Long sceneId, String type, String messageType, String chatScene, String content, String fileList);

    /**
     * 查询对话历史（分页）
     *
     * @param req 查询请求参数
     * @return 分页对话历史列表
     */
    QueryChatHistoryResp queryChatHistory(QueryChatHistoryReq req);

    /**
     * 保存聊天对（用户问题 + AI回答）
     * 只有在调用大模型成功后才调用此方法，确保问题和回答一起入库
     *
     * @param userId           用户ID
     * @param sceneId          场景ID（可选）
     * @param chatScene        聊天场景 (SCRIPT/IMAGE/VIDEO/AUDIO/BGM)
     * @param userQuestion     用户问题内容
     * @param aiAnswer         AI回答内容
     * @param aiAnswerFileList AI回答的文件列表（JSON数组格式，可选）
     */
    void saveChatPair(String userId, Long sceneId, String chatScene,
                      String userQuestion, String aiAnswer, String aiAnswerFileList);

    /**
     * 保存聊天对（用户问题 + AI回答，支持记录用户提示词）
     * 只有在调用大模型成功后才调用此方法，确保问题和回答一起入库
     *
     * @param userId           用户ID
     * @param sceneId          场景ID（可选）
     * @param chatScene        聊天场景 (SCRIPT/IMAGE/VIDEO/AUDIO/BGM)
     * @param userQuestion     用户问题内容
     * @param aiAnswer         AI回答内容
     * @param aiAnswerFileList AI回答的文件列表（JSON数组格式，可选）
     * @param userPrompt       用户提示词（仅当保存AI_ANSWER时记录，最多2000字符）
     */
    void saveChatPair(String userId, Long sceneId, String chatScene,
                      String userQuestion, String aiAnswer, String aiAnswerFileList, String userPrompt);
}
