package com.storycraft.service;

import com.storycraft.domain.QuestionDO;

/**
 * 问题服务接口
 *
 * @author szzj
 * @date 2025/10/21
 */
public interface QuestionService {
    /**
     * 保存问题
     *
     * @param question 问题数据对象
     * @return 保存后的问题ID
     */
    Long saveQuestion(QuestionDO question);

    /**
     * 根据场景ID查询问题
     *
     * @param sceneId 场景ID
     * @return 问题数据对象，若不存在则返回null
     */
    QuestionDO getQuestionBySceneId(Long sceneId);

    /**
     * 更新问题
     *
     * @param question 问题数据对象
     */
    void updateQuestion(QuestionDO question);

    /**
     * 删除问题
     *
     * @param questionId 问题ID
     */
    void deleteQuestion(Long questionId);

    /**
     * 根据场景ID删除问题
     *
     * @param sceneId 场景ID
     */
    void deleteQuestionBySceneId(Long sceneId);
}