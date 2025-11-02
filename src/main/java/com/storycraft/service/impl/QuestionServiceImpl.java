package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.storycraft.domain.QuestionDO;
import com.storycraft.mapper.QuestionMapper;
import com.storycraft.service.QuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 问题服务实现类
 *
 * @author szzj
 * @date 2025/10/21
 */
@Slf4j
@Service
public class QuestionServiceImpl implements QuestionService {

    @Autowired
    private QuestionMapper questionMapper;

    @Override
    public Long saveQuestion(QuestionDO question) {
        questionMapper.insert(question);
        return question.getId();
    }

    @Override
    public QuestionDO getQuestionBySceneId(Long sceneId) {
        log.debug("开始查询问题 - sceneId: {}", sceneId);
        QueryWrapper<QuestionDO> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("scene_id", sceneId);
        QuestionDO question = questionMapper.selectOne(queryWrapper);
        if (question != null) {
            log.info("问题查询成功 - sceneId: {}, questionId: {}, title: {}",
                    sceneId, question.getId(), question.getTitle());
        } else {
            log.info("问题查询返回null - sceneId: {}", sceneId);
        }
        return question;
    }

    @Override
    public void updateQuestion(QuestionDO question) {
        if (question == null || question.getId() == null) {
            throw new IllegalArgumentException("问题对象或ID不能为空");
        }
        log.debug("开始更新问题 - questionId: {}", question.getId());
        questionMapper.updateById(question);
        log.info("问题更新成功 - questionId: {}, title: {}", question.getId(), question.getTitle());
    }

    @Override
    public void deleteQuestion(Long questionId) {
        questionMapper.deleteById(questionId);
    }

    @Override
    public void deleteQuestionBySceneId(Long sceneId) {
        QueryWrapper<QuestionDO> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("scene_id", sceneId);
        questionMapper.delete(queryWrapper);
    }
}
