package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.storycraft.domain.AttachmentDO;
import com.storycraft.domain.ChatHistoryDO;
import com.storycraft.infrastructure.repository.ChatHistoryRepository;
import com.storycraft.mapper.ChatHistoryMapper;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.service.ChatHistoryService;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.web.dto.chat.ChatHistoryFileResp;
import com.storycraft.web.dto.chat.ChatHistoryResp;
import com.storycraft.web.dto.chat.QueryChatHistoryReq;
import com.storycraft.web.dto.chat.QueryChatHistoryResp;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.function.Function;

/**
 * 对话历史服务实现
 * 提供对话历史记录的统一管理
 *
 * @author szzj
 * @date 2025/10/11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatHistoryServiceImpl implements ChatHistoryService {

    private final ChatHistoryRepository chatHistoryRepository;
    private final ChatHistoryMapper chatHistoryMapper;
    private final AttachmentMapper attachmentMapper;
    private final FileUrlGenerator fileUrlGenerator;

    private static final TypeReference<List<String>> FILE_ID_LIST_TYPE = new TypeReference<>() {};
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 消息类型映射
    private static final Map<String, String> TYPE_DESC_MAP = new HashMap<>();
    // 聊天场景映射
    private static final Map<String, String> CHAT_SCENE_DESC_MAP = new HashMap<>();

    static {
        TYPE_DESC_MAP.put("USER_QUESTION", "用户问题");
        TYPE_DESC_MAP.put("AI_ANSWER", "AI回答");

        CHAT_SCENE_DESC_MAP.put("SCRIPT", "生成剧本");
        CHAT_SCENE_DESC_MAP.put("IMAGE", "生成图片");
        CHAT_SCENE_DESC_MAP.put("AUDIO", "生成音频");
        CHAT_SCENE_DESC_MAP.put("VIDEO", "生成视频");
        CHAT_SCENE_DESC_MAP.put("BGM", "生成背景音乐");
        CHAT_SCENE_DESC_MAP.put("OTHER", "其他");
    }

    @Override
    public void saveUserQuestion(String userId, String chatScene, String content, Long sceneId) {
        saveChatHistory(userId, sceneId, "USER_QUESTION", "TEXT", chatScene, content, null);
    }

    @Override
    public void saveAiAnswer(String userId, String chatScene, String content) {
        saveChatHistory(userId, "AI_ANSWER", "TEXT", chatScene, content);
    }

    @Override
    public Long saveAiAnswerAndReturnId(String userId, Long sceneId, String chatScene, String content) {
        try {
            // 参数校验
            if (userId == null || userId.trim().isEmpty()) {
                log.warn("保存对话历史失败: userId 为空");
                return null;
            }

            if (content == null || content.trim().isEmpty()) {
                log.warn("保存对话历史失败: content 为空 - userId: {}", userId);
                return null;
            }

            ChatHistoryDO chatHistory = new ChatHistoryDO();
            chatHistory.setUserId(userId);
            chatHistory.setSceneId(sceneId);
            chatHistory.setType("AI_ANSWER");
            chatHistory.setMessageType("FILE");
            chatHistory.setChatScene(chatScene);
            chatHistory.setContent(content);
            chatHistory.setFileList(null);  // 初始为空，后续异步更新
            chatHistory.setSendTime(LocalDateTime.now());
            chatHistory.setCreateTime(LocalDateTime.now());
            chatHistory.setUpdateTime(LocalDateTime.now());

            chatHistoryRepository.save(chatHistory);
            log.info("保存对话历史成功并返回ID - userId: {}, sceneId: {}, chatHistoryId: {}, chatScene: {}",
                    userId, sceneId, chatHistory.getId(), chatScene);

            return chatHistory.getId();

        } catch (Exception e) {
            log.error("保存对话历史失败 - userId: {}, sceneId: {}, chatScene: {}",
                    userId, sceneId, chatScene, e);
            return null;
        }
    }

    @Override
    public void saveChatHistory(String userId, String type, String messageType, String chatScene, String content) {
        saveChatHistory(userId, null, type, messageType, chatScene, content, null);
    }

    @Override
    public void saveChatHistory(String userId, String type, String messageType, String chatScene, String content, String fileList) {
        saveChatHistory(userId, null, type, messageType, chatScene, content, fileList);
    }

    @Override
    public void saveChatHistory(String userId, Long sceneId, String type, String messageType, String chatScene, String content, String fileList) {
        try {
            // 参数校验
            if (userId == null || userId.trim().isEmpty()) {
                log.warn("保存对话历史失败: userId 为空");
                return;
            }

            if (content == null || content.trim().isEmpty()) {
                log.warn("保存对话历史失败: content 为空 - userId: {}", userId);
                return;
            }

            ChatHistoryDO chatHistory = new ChatHistoryDO();
            chatHistory.setUserId(userId);
            chatHistory.setSceneId(sceneId);  // 设置场景ID
            chatHistory.setType(type != null ? type : "USER_QUESTION");
            chatHistory.setMessageType(messageType != null ? messageType : "TEXT");
            chatHistory.setChatScene(chatScene != null ? chatScene : "OTHER");
            chatHistory.setContent(content);
            chatHistory.setFileList(fileList);  // 设置文件ID列表
            chatHistory.setSendTime(LocalDateTime.now());
            chatHistory.setCreateTime(LocalDateTime.now());
            chatHistory.setUpdateTime(LocalDateTime.now());

            chatHistoryRepository.save(chatHistory);
            log.info("保存对话历史成功 - userId: {}, sceneId: {}, type: {}, scene: {}, contentLength: {}, hasFiles: {}",
                    userId, sceneId, type, chatScene, content.length(), fileList != null);

        } catch (Exception e) {
            log.error("保存对话历史失败 - userId: {}, sceneId: {}, type: {}, scene: {}",
                    userId, sceneId, type, chatScene, e);
            // 对话历史保存失败不影响主流程，只记录日志
        }
    }

    @Override
    public QueryChatHistoryResp queryChatHistory(QueryChatHistoryReq req) {
        log.info("查询对话历史 - sceneId: {}, chatScene: {}, type: {}, pageNum: {}, pageSize: {}",
                req.getSceneId(), req.getChatScene(), req.getType(), req.getPageNum(), req.getPageSize());

        // 构建查询条件
        LambdaQueryWrapper<ChatHistoryDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChatHistoryDO::getSceneId, req.getSceneId());

        if (req.getChatScene() != null && !req.getChatScene().isEmpty()) {
            wrapper.eq(ChatHistoryDO::getChatScene, req.getChatScene());
        }

        if (req.getType() != null && !req.getType().isEmpty()) {
            wrapper.eq(ChatHistoryDO::getType, req.getType());
        }

        // 按发送时间倒序排列（最新的在前）
        wrapper.orderByAsc(ChatHistoryDO::getSendTime);

        // 分页查询
        int pageSize = Math.min(req.getPageSize(), 100); // 最大100条
        Page<ChatHistoryDO> page = new Page<>(req.getPageNum(), pageSize);
        Page<ChatHistoryDO> resultPage = chatHistoryMapper.selectPage(page, wrapper);

        // 转换为响应对象
        List<ChatHistoryDO> chatHistories = resultPage.getRecords();
        Map<Long, AttachmentDO> attachmentMap = buildAttachmentMap(chatHistories);

        List<ChatHistoryResp> records = chatHistories.stream()
                .map(item -> convertToResp(item, attachmentMap))
                .collect(Collectors.toList());

        // 构建响应
        QueryChatHistoryResp resp = new QueryChatHistoryResp();
        resp.setRecords(records);
        resp.setTotal(resultPage.getTotal());
        resp.setPageNum(req.getPageNum());
        resp.setPageSize(pageSize);
        resp.setTotalPages((int) Math.ceil((double) resultPage.getTotal() / pageSize));

        log.info("查询对话历史成功 - sceneId: {}, total: {}, pageNum: {}, pageSize: {}",
                req.getSceneId(), resultPage.getTotal(), req.getPageNum(), pageSize);

        return resp;
    }

    /**
     * 转换为响应对象
     */
    private ChatHistoryResp convertToResp(ChatHistoryDO chatHistory, Map<Long, AttachmentDO> attachmentMap) {
        ChatHistoryResp resp = new ChatHistoryResp();
        resp.setId(chatHistory.getId());
        resp.setUserId(chatHistory.getUserId());
        resp.setType(chatHistory.getType());
        resp.setTypeDesc(TYPE_DESC_MAP.getOrDefault(chatHistory.getType(), chatHistory.getType()));
        resp.setSendTime(chatHistory.getSendTime());
        resp.setMessageType(chatHistory.getMessageType());
        resp.setChatScene(chatHistory.getChatScene());
        resp.setChatSceneDesc(CHAT_SCENE_DESC_MAP.getOrDefault(chatHistory.getChatScene(), chatHistory.getChatScene()));
        resp.setContent(chatHistory.getContent());
        resp.setUserPrompt(chatHistory.getUserPrompt());  // 映射用户提示词字段
        resp.setFiles(buildFileRespList(chatHistory.getFileList(), attachmentMap));
        resp.setCreateTime(chatHistory.getCreateTime());
        resp.setCover(fileUrlGenerator.generateDownloadUrl(chatHistory.getCover()));
        return resp;
    }

    /**
     * 构建附件映射，避免重复查询
     */
    private Map<Long, AttachmentDO> buildAttachmentMap(List<ChatHistoryDO> chatHistories) {
        if (chatHistories == null || chatHistories.isEmpty()) {
            return Collections.emptyMap();
        }

        Set<Long> attachmentIds = new HashSet<>();
        for (ChatHistoryDO history : chatHistories) {
            List<String> fileIdList = parseFileIdList(history.getFileList());
            for (String fileId : fileIdList) {
                Long parsedId = parseFileId(fileId);
                if (parsedId != null) {
                    attachmentIds.add(parsedId);
                }
            }
        }

        if (attachmentIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<AttachmentDO> attachments = attachmentMapper.selectBatchIds(attachmentIds);
        if (attachments == null || attachments.isEmpty()) {
            return Collections.emptyMap();
        }

        return attachments.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(AttachmentDO::getId, Function.identity()));
    }

    /**
     * 构建文件响应列表
     */
    private List<ChatHistoryFileResp> buildFileRespList(String fileListJson, Map<Long, AttachmentDO> attachmentMap) {
        List<String> fileIdList = parseFileIdList(fileListJson);
        if (fileIdList.isEmpty()) {
            return Collections.emptyList();
        }

        List<ChatHistoryFileResp> files = new ArrayList<>();
        for (String rawFileId : fileIdList) {
            String trimmedId = rawFileId != null ? rawFileId.trim() : null;
            if (trimmedId == null || trimmedId.isEmpty()) {
                continue;
            }

            Long parsedId = parseFileId(trimmedId);
            if (parsedId != null) {
                AttachmentDO attachment = attachmentMap.get(parsedId);
                ChatHistoryFileResp fileResp = new ChatHistoryFileResp();
                fileResp.setFileId(String.valueOf(parsedId));

                if (attachment != null) {
                    fileResp.setFileName(attachment.getFileName());
                    fileResp.setFileType(attachment.getFileType());
                    fileResp.setFileSize(attachment.getFileSize());
                    fileResp.setDownloadUrl(fileUrlGenerator.generateDownloadUrl(String.valueOf(parsedId), attachment.getFileName()));
                } else {
                    fileResp.setDownloadUrl(fileUrlGenerator.generateDownloadUrl(String.valueOf(parsedId)));
                    log.warn("附件记录不存在或已删除，无法补充文件详情 - fileId: {}", parsedId);
                }

                files.add(fileResp);
                continue;
            }

            if (isUrl(trimmedId)) {
                ChatHistoryFileResp fileResp = new ChatHistoryFileResp();
                fileResp.setDownloadUrl(trimmedId);
                files.add(fileResp);
            } else {
                log.warn("无法识别的文件标识，已忽略 - value: {}", trimmedId);
            }
        }

        return files;
    }

    /**
     * 解析文件ID列表
     */
    private List<String> parseFileIdList(String fileListJson) {
        if (fileListJson == null || fileListJson.trim().isEmpty()) {
            return Collections.emptyList();
        }

        try {
            return objectMapper.readValue(fileListJson, FILE_ID_LIST_TYPE);
        } catch (Exception e) {
            log.warn("文件列表解析失败，已按空列表处理 - fileList: {}", fileListJson);
            return Collections.emptyList();
        }
    }

    /**
     * 尝试将字符串解析为 Long
     */
    private Long parseFileId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * 判断字符串是否为URL
     */
    private boolean isUrl(String value) {
        String lowerCase = value.toLowerCase();
        return lowerCase.startsWith("http://") || lowerCase.startsWith("https://");
    }

    @Override
    public void saveChatPair(String userId, Long sceneId, String chatScene,
                             String userQuestion, String aiAnswer, String aiAnswerFileList) {
        saveChatPair(userId, sceneId, chatScene, userQuestion, aiAnswer, aiAnswerFileList, null);
    }

    @Override
    public void saveChatPair(String userId, Long sceneId, String chatScene,
                             String userQuestion, String aiAnswer, String aiAnswerFileList, String userPrompt) {
        try {
            // 参数校验
            if (userId == null || userId.trim().isEmpty()) {
                log.warn("保存聊天对失败: userId 为空");
                return;
            }

            if (userQuestion == null || userQuestion.trim().isEmpty()) {
                log.warn("保存聊天对失败: userQuestion 为空 - userId: {}", userId);
                return;
            }

            if (aiAnswer == null || aiAnswer.trim().isEmpty()) {
                log.warn("保存聊天对失败: aiAnswer 为空 - userId: {}", userId);
                return;
            }

            LocalDateTime now = LocalDateTime.now();

            // 1. 保存用户问题
            ChatHistoryDO userQuestionHistory = new ChatHistoryDO();
            userQuestionHistory.setUserId(userId);
            userQuestionHistory.setSceneId(sceneId);
            userQuestionHistory.setType("USER_QUESTION");
            userQuestionHistory.setMessageType("TEXT");
            userQuestionHistory.setChatScene(chatScene != null ? chatScene : "OTHER");
            userQuestionHistory.setContent(userQuestion);
            userQuestionHistory.setFileList(null);
            userQuestionHistory.setSendTime(now);
            userQuestionHistory.setCreateTime(now);
            userQuestionHistory.setUpdateTime(now);

            chatHistoryRepository.save(userQuestionHistory);
            log.info("保存用户问题成功 - userId: {}, sceneId: {}, chatScene: {}", userId, sceneId, chatScene);

            // 2. 保存AI回答
            ChatHistoryDO aiAnswerHistory = new ChatHistoryDO();
            aiAnswerHistory.setUserId(userId);
            aiAnswerHistory.setSceneId(sceneId);
            aiAnswerHistory.setType("AI_ANSWER");
            aiAnswerHistory.setMessageType(aiAnswerFileList != null && !aiAnswerFileList.isEmpty() ? "FILE" : "TEXT");
            aiAnswerHistory.setChatScene(chatScene != null ? chatScene : "OTHER");
            aiAnswerHistory.setContent(aiAnswer);
            aiAnswerHistory.setFileList(aiAnswerFileList);
            // 记录用户提示词（AI_ANSWER 时记录）
            if (userPrompt != null && !userPrompt.isEmpty()) {
                // 限制长度不超过 2000 字符
                String truncatedPrompt = userPrompt.length() > 2000
                    ? userPrompt.substring(0, 2000)
                    : userPrompt;
                aiAnswerHistory.setUserPrompt(truncatedPrompt);
            }
            aiAnswerHistory.setSendTime(now);
            aiAnswerHistory.setCreateTime(now);
            aiAnswerHistory.setUpdateTime(now);

            chatHistoryRepository.save(aiAnswerHistory);
            log.info("保存AI回答成功 - userId: {}, sceneId: {}, chatScene: {}, hasFiles: {}, hasUserPrompt: {}",
                    userId, sceneId, chatScene, aiAnswerFileList != null, userPrompt != null);

            log.info("保存聊天对成功 - userId: {}, sceneId: {}, chatScene: {}", userId, sceneId, chatScene);

        } catch (Exception e) {
            log.error("保存聊天对失败 - userId: {}, sceneId: {}, chatScene: {}",
                    userId, sceneId, chatScene, e);
            // 对话历史保存失败不影响主流程，只记录日志
        }
    }
}
