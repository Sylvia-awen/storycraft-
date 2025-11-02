package com.storycraft.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.domain.ChatHistoryDO;
import com.storycraft.mapper.ChatHistoryMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * ChatHistory 仓储
 * 负责对话历史数据的持久化与查询
 *
 * @author szzj
 * @date 2025/10/06
 */
@Component
@AllArgsConstructor
public class ChatHistoryRepository {

    private final ChatHistoryMapper chatHistoryMapper;

    /**
     * 保存对话历史记录
     */
    @Transactional(rollbackFor = Exception.class)
    public Long save(ChatHistoryDO chatHistoryDO) {
        if (chatHistoryDO == null) {
            return null;
        }

        chatHistoryMapper.insert(chatHistoryDO);
        return chatHistoryDO.getId();
    }

    /**
     * 根据ID查询
     */
    public ChatHistoryDO getById(Long id) {
        if (id == null) {
            return null;
        }
        return chatHistoryMapper.selectById(id);
    }

    /**
     * 根据用户ID查询对话历史
     */
    public List<ChatHistoryDO> listByUserId(String userId) {
        if (userId == null || userId.isEmpty()) {
            return new ArrayList<>();
        }

        return chatHistoryMapper.selectList(
                new LambdaQueryWrapper<ChatHistoryDO>()
                        .eq(ChatHistoryDO::getUserId, userId)
                        .orderByDesc(ChatHistoryDO::getSendTime));
    }

    /**
     * 根据用户ID和聊天场景查询对话历史
     */
    public List<ChatHistoryDO> listByUserIdAndScene(String userId, String chatScene) {
        if (userId == null || userId.isEmpty()) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<ChatHistoryDO> wrapper = new LambdaQueryWrapper<ChatHistoryDO>()
                .eq(ChatHistoryDO::getUserId, userId)
                .orderByDesc(ChatHistoryDO::getSendTime);

        if (chatScene != null && !chatScene.isEmpty()) {
            wrapper.eq(ChatHistoryDO::getChatScene, chatScene);
        }

        return chatHistoryMapper.selectList(wrapper);
    }

    /**
     * 删除对话历史记录
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        if (id == null) {
            return;
        }
        chatHistoryMapper.deleteById(id);
    }
}
