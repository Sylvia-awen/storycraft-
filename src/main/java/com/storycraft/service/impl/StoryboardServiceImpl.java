package com.storycraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.storycraft.common.AttachmentType;
import com.storycraft.common.FileUrlGenerator;
import com.storycraft.common.GenerationStatus;
import com.storycraft.domain.AttachmentDO;
import com.storycraft.domain.StoryboardDO;
import com.storycraft.mapper.AttachmentMapper;
import com.storycraft.mapper.StoryboardMapper;
import com.storycraft.remote.file.service.FileService;
import com.storycraft.service.AiService;
import com.storycraft.service.QuestionService;
import com.storycraft.service.StoryboardService;
import com.storycraft.domain.QuestionDO;
import com.storycraft.util.image.ImageTextRenderer;
import com.storycraft.util.video.FFmpegUtil;
import com.storycraft.web.dto.ai.GenerateImageReq;
import com.storycraft.web.dto.ai.GenerateVideoReq;
import com.storycraft.web.dto.ai.VideoProgressReq;
import com.storycraft.web.dto.ai.VideoProgressResp;
import com.storycraft.web.dto.common.ReorderReq;
import com.storycraft.web.dto.storyboard.CreateSpecialStoryboardReq;
import com.storycraft.web.dto.storyboard.CreateStoryboardReq;
import com.storycraft.web.dto.storyboard.RegenerateStoryboardReq;
import com.storycraft.web.dto.storyboard.StoryboardResp;
import com.storycraft.web.dto.storyboard.UpdateStoryboardReq;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 分镜服务实现
 *
 * @author szzj
 * @date 2025/10/08
 */
@Slf4j
@Service
@AllArgsConstructor
public class StoryboardServiceImpl implements StoryboardService {

    private final StoryboardMapper storyboardMapper;
    private final AttachmentMapper attachmentMapper;
    private final FileUrlGenerator fileUrlGenerator;
    private final FileService fileService;
    private final AiService aiService;
    private final QuestionService questionService;

    @Override
    public StoryboardResp createStoryboard(CreateStoryboardReq req) {
        // 根据fileId查询附件信息
        LambdaQueryWrapper<AttachmentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AttachmentDO::getId, req.getFileId());
        AttachmentDO attachment = attachmentMapper.selectOne(wrapper);

        // 根据附件类型设置generateType: IMAGE->1, VIDEO->2
        Integer generateType = null;
        Long duration = null;  // 从附件中获取时长
        if (attachment != null) {
            if (attachment.getFileType() != null) {
                if ("IMAGE".equalsIgnoreCase(attachment.getFileType())) {
                    generateType = 1;
                } else if ("VIDEO".equalsIgnoreCase(attachment.getFileType())) {
                    generateType = 2;
                }
            }
            // 获取附件的时长(毫秒)
            duration = attachment.getDuration();
        }

        // 如果没有获取到duration,使用默认值5000毫秒
        if (duration == null || duration == 0) {
            duration = 5000L;
            log.warn("未找到附件时长,使用默认值: {} 毫秒", duration);
        }

        // 推断时间轴：查询该场景下最后一个分镜的结束时间
        LambdaQueryWrapper<StoryboardDO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(StoryboardDO::getSceneId, req.getSceneId())
                .orderByDesc(StoryboardDO::getEndTime)
                .last("LIMIT 1");
        StoryboardDO lastStoryboard = storyboardMapper.selectOne(queryWrapper);

        // 计算开始时间和结束时间
        Long startTime = 0L;  // 默认从0开始
        if (lastStoryboard != null && lastStoryboard.getEndTime() != null) {
            startTime = lastStoryboard.getEndTime();  // 使用最后一个分镜的结束时间
        }
        Long endTime = startTime + duration;  // 结束时间 = 开始时间 + 时长

        log.info("创建分镜 - sceneId: {}, startTime: {}, endTime: {}, duration: {}",
                req.getSceneId(), startTime, endTime, duration);

        // 如果是视频类型,提取首帧作为封面
        String coverFileId = null;
        if (generateType != null && generateType == 2) {  // 2表示视频
            try {
                log.info("检测到视频类型,开始提取首帧作为封面 - fileId: {}", req.getFileId());

                // 1. 下载视频文件
                byte[] videoBytes = fileService.downloadFile(req.getFileId());
                log.info("视频下载成功 - size: {} bytes", videoBytes.length);

                // 2. 提取视频首帧
                byte[] coverImageBytes = FFmpegUtil.extractFirstFrameBytes(videoBytes);
                log.info("视频首帧提取成功 - size: {} bytes", coverImageBytes.length);

                // 3. 上传封面图片到文件服务
                // 获取userId (从attachment中获取或使用默认值)
                String userId = attachment != null ? attachment.getUserId() : "system";
                coverFileId = fileService.uploadFile(userId, coverImageBytes, AttachmentType.FILE_TYPE_IMAGE);
                log.info("封面上传成功 - coverFileId: {}", coverFileId);

            } catch (Exception e) {
                log.error("提取视频封面失败 - fileId: {}", req.getFileId(), e);
                // 封面提取失败不影响分镜创建,继续执行
            }
        }

        // 构建分镜 DO 对象
        StoryboardDO storyboardDO = new StoryboardDO();
        storyboardDO.setSceneId(req.getSceneId());
        storyboardDO.setStoryboardOrder(req.getStoryboardOrder());
        storyboardDO.setGenerateType(generateType);  // 从附件表查询得到
        storyboardDO.setModelName(null);  // 不再存储
        storyboardDO.setUserPrompt(req.getUserPrompt());  // 保存用户提示词
        storyboardDO.setStartTime(startTime);  // 自动推断的开始时间
        storyboardDO.setEndTime(endTime);  // 自动推断的结束时间
        storyboardDO.setFileId(req.getFileId());
        storyboardDO.setCoverFileId(coverFileId);  // 设置封面文件ID
        storyboardDO.setCreateTime(LocalDateTime.now());
        storyboardDO.setUpdateTime(LocalDateTime.now());

        // 保存到数据库
        storyboardMapper.insert(storyboardDO);

        // 构建响应对象
        StoryboardResp resp = new StoryboardResp();
        BeanUtils.copyProperties(storyboardDO, resp);
        resp.setFileId(storyboardDO.getFileId());  // 新增:返回文件ID
        resp.setFileUrl(fileUrlGenerator.generateDownloadUrl(storyboardDO.getFileId()));
        // 返回封面信息
        if (storyboardDO.getCoverFileId() != null) {
            resp.setCoverFileId(storyboardDO.getCoverFileId());
            resp.setCoverFileUrl(fileUrlGenerator.generateDownloadUrl(storyboardDO.getCoverFileId()));
        }
        return resp;
    }

    @Override
    public StoryboardResp createSpecialStoryboard(CreateSpecialStoryboardReq req) {
        log.info("记录问题信息到问题表 - sceneId: {}, 试题标题: {}, 选项数: {}",
                req.getSceneId(), req.getQuestionInfo().getTitle(), req.getQuestionInfo().getOptions().size());

        // 1. 将options转换为JSON字符串
        String optionsJson = null;
        try {
            optionsJson = new com.fasterxml.jackson.databind.ObjectMapper()
                    .writeValueAsString(req.getQuestionInfo().getOptions());
            log.info("选项列表已转换为JSON格式: {}", optionsJson);
        } catch (Exception e) {
            log.error("转换选项列表为JSON失败", e);
            throw new RuntimeException("转换选项列表为JSON失败: " + e.getMessage());
        }

        // 2. 检查该场景是否已有问题（一对一关系）
        QuestionDO existingQuestion = questionService.getQuestionBySceneId(req.getSceneId());
        Long questionId;

        if (existingQuestion != null) {
            // 如果存在，更新现有记录
            log.info("该场景已存在问题记录，准备更新 - sceneId: {}, 原questionId: {}",
                    req.getSceneId(), existingQuestion.getId());

            existingQuestion.setTitle(req.getQuestionInfo().getTitle());
            existingQuestion.setOptions(optionsJson);

            questionService.updateQuestion(existingQuestion);
            questionId = existingQuestion.getId();

            log.info("问题信息已成功更新 - questionId: {}, sceneId: {}", questionId, req.getSceneId());
        } else {
            // 如果不存在，创建新记录
            QuestionDO questionDO = new QuestionDO();
            questionDO.setSceneId(req.getSceneId());
            questionDO.setTitle(req.getQuestionInfo().getTitle());
            questionDO.setOptions(optionsJson);

            questionId = questionService.saveQuestion(questionDO);
            log.info("问题信息已成功保存 - questionId: {}, sceneId: {}", questionId, req.getSceneId());
        }

        // 3. 构建响应对象（返回存根响应）
        StoryboardResp resp = new StoryboardResp();
        resp.setId(questionId);
        resp.setSceneId(req.getSceneId());
        resp.setStoryboardOrder(req.getStoryboardOrder());
        resp.setGenerateType(3);  // 问题类型

        log.info("问题记录完成 - questionId: {}, sceneId: {}", questionId, req.getSceneId());
        return resp;
    }

    @Override
    public StoryboardResp updateStoryboard(UpdateStoryboardReq req) {
        // 查询分镜是否存在
        StoryboardDO storyboardDO = storyboardMapper.selectById(req.getId());
        if (storyboardDO == null) {
            throw new RuntimeException("分镜不存在");
        }

        // 只更新允许的字段
        storyboardDO.setStoryboardOrder(req.getStoryboardOrder());
        storyboardDO.setStartTime(req.getStartTime());
        storyboardDO.setEndTime(req.getEndTime());
        storyboardDO.setUpdateTime(LocalDateTime.now());

        // 更新到数据库
        storyboardMapper.updateById(storyboardDO);

        // 构建响应对象
        StoryboardResp resp = new StoryboardResp();
        BeanUtils.copyProperties(storyboardDO, resp);
        resp.setFileId(storyboardDO.getFileId());  // 新增:返回文件ID
        resp.setFileUrl(fileUrlGenerator.generateDownloadUrl(storyboardDO.getFileId()));  // 新增:返回文件下载地址
        // 返回封面信息
        if (storyboardDO.getCoverFileId() != null) {
            resp.setCoverFileId(storyboardDO.getCoverFileId());
            resp.setCoverFileUrl(fileUrlGenerator.generateDownloadUrl(storyboardDO.getCoverFileId()));
        }
        return resp;
    }

    @Override
    public void deleteStoryboard(Long id) {
        storyboardMapper.deleteById(id);
    }

    @Override
    public List<StoryboardResp> listBySceneId(Long sceneId) {
        LambdaQueryWrapper<StoryboardDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StoryboardDO::getSceneId, sceneId)
                .orderByAsc(StoryboardDO::getStoryboardOrder);

        List<StoryboardDO> storyboardDOList = storyboardMapper.selectList(wrapper);

        return storyboardDOList.stream()
                .map(storyboardDO -> {
                    StoryboardResp resp = new StoryboardResp();
                    BeanUtils.copyProperties(storyboardDO, resp);
                    resp.setFileId(storyboardDO.getFileId());  // 新增:返回文件ID
                    resp.setFileUrl(fileUrlGenerator.generateDownloadUrl(storyboardDO.getFileId()));  // 新增:返回文件下载地址
                    // 返回封面信息
                    if (storyboardDO.getCoverFileId() != null) {
                        resp.setCoverFileId(storyboardDO.getCoverFileId());
                        resp.setCoverFileUrl(fileUrlGenerator.generateDownloadUrl(storyboardDO.getCoverFileId()));
                    }
                    return resp;
                })
                .collect(Collectors.toList());
    }

    @Override
    public void reorderStoryboard(ReorderReq req) {
        if (req.getIds() == null || req.getIds().isEmpty()) {
            return;
        }

        // 按照入参顺序更新排序号
        for (int i = 0; i < req.getIds().size(); i++) {
            Long storyboardId = req.getIds().get(i);
            StoryboardDO storyboardDO = storyboardMapper.selectById(storyboardId);
            if (storyboardDO != null) {
                storyboardDO.setStoryboardOrder(i + 1);
                storyboardDO.setUpdateTime(LocalDateTime.now());
                storyboardMapper.updateById(storyboardDO);
            }
        }
        log.info("分镜重新排序完成，共处理 {} 条记录", req.getIds().size());
    }

    @Override
    public StoryboardResp regenerateStoryboard(RegenerateStoryboardReq req) {
        log.info("开始重新生成分镜 - storyboardId: {}", req.getStoryboardId());

        // 1. 查询分镜信息
        StoryboardDO storyboardDO = storyboardMapper.selectById(req.getStoryboardId());
        if (storyboardDO == null) {
            throw new IllegalArgumentException("分镜不存在，storyboardId: " + req.getStoryboardId());
        }

        // 2. 验证必要字段
        if (storyboardDO.getUserPrompt() == null || storyboardDO.getUserPrompt().trim().isEmpty()) {
            throw new IllegalArgumentException("分镜的user_prompt为空，无法重新生成");
        }
        if (storyboardDO.getGenerateType() == null) {
            throw new IllegalArgumentException("分镜的generateType为空，无法判断生成类型");
        }

        String oldFileId = storyboardDO.getFileId(); // 保存旧的fileId
        String newFileId;
        String newCoverFileId = null;

        // 3. 根据generateType判断是图片还是视频
        if (storyboardDO.getGenerateType() == 1) {
            // 图片生成（同步）
            log.info("重新生成图片 - prompt: {}", storyboardDO.getUserPrompt());
            newFileId = regenerateImage(storyboardDO);
        } else if (storyboardDO.getGenerateType() == 2) {
            // 视频生成（同步等待）
            log.info("重新生成视频 - prompt: {}", storyboardDO.getUserPrompt());
            newFileId = regenerateVideo(storyboardDO);

            // 提取视频封面
            newCoverFileId = extractVideoCover(newFileId);
        } else {
            throw new IllegalArgumentException("不支持的generateType: " + storyboardDO.getGenerateType());
        }

        // 4. 更新StoryboardDO的fileId
        storyboardDO.setFileId(newFileId);
        if (newCoverFileId != null) {
            storyboardDO.setCoverFileId(newCoverFileId);
        }
        storyboardDO.setUpdateTime(LocalDateTime.now());
        storyboardMapper.updateById(storyboardDO);

        // 5. 更新AttachmentDO的fileUrl
        updateAttachmentFileUrl(oldFileId, newFileId);

        log.info("分镜重新生成成功 - storyboardId: {}, newFileId: {}", req.getStoryboardId(), newFileId);

        // 6. 构建响应
        StoryboardResp resp = new StoryboardResp();
        BeanUtils.copyProperties(storyboardDO, resp);
        resp.setFileId(newFileId);
        resp.setFileUrl(fileUrlGenerator.generateDownloadUrl(newFileId));
        if (newCoverFileId != null) {
            resp.setCoverFileId(newCoverFileId);
            resp.setCoverFileUrl(fileUrlGenerator.generateDownloadUrl(newCoverFileId));
        }
        return resp;
    }

    /**
     * 重新生成图片
     */
    private String regenerateImage(StoryboardDO storyboardDO) {
        // 构造请求
        GenerateImageReq req = new GenerateImageReq();
        req.setSceneId(storyboardDO.getSceneId());
        req.setUserInput(storyboardDO.getUserPrompt());
        req.setImageCount(1); // 只生成一张图片

        // 计算duration
        if (storyboardDO.getStartTime() != null && storyboardDO.getEndTime() != null) {
            Long duration = storyboardDO.getEndTime() - storyboardDO.getStartTime();
            req.setDurationMillis(duration.intValue());
        }

        // 调用生成服务
        List<String> downloadUrls = aiService.generateImage(req);
        if (downloadUrls == null || downloadUrls.isEmpty()) {
            throw new RuntimeException("图片生成失败，返回为空");
        }

        // 从下载URL中解析fileId
        String downloadUrl = downloadUrls.get(0);
        String fileId = extractFileIdFromUrl(downloadUrl);

        log.info("图片生成成功 - fileId: {}, downloadUrl: {}", fileId, downloadUrl);
        return fileId;
    }

    /**
     * 重新生成视频（同步等待）
     */
    private String regenerateVideo(StoryboardDO storyboardDO) {
        // 构造请求
        GenerateVideoReq req = new GenerateVideoReq();
        req.setSceneId(String.valueOf(storyboardDO.getSceneId()));
        req.setUserMessage(storyboardDO.getUserPrompt());
        req.setUseImageGeneration(false); // 文本生成视频

        // 计算duration
        if (storyboardDO.getStartTime() != null && storyboardDO.getEndTime() != null) {
            Long duration = storyboardDO.getEndTime() - storyboardDO.getStartTime();
            req.setDurationMillis(duration.intValue());
        }

        // 调用异步生成服务，获取chatHistoryId
        Long chatHistoryId = aiService.generateVideo(req);
        if (chatHistoryId == null) {
            throw new RuntimeException("视频生成失败，chatHistoryId为空");
        }

        log.info("视频生成任务已提交 - chatHistoryId: {}", chatHistoryId);

        // 轮询查询进度，直到完成
        String fileId = pollVideoProgress(chatHistoryId);

        log.info("视频生成成功 - fileId: {}", fileId);
        return fileId;
    }

    /**
     * 轮询查询视频生成进度
     */
    private String pollVideoProgress(Long chatHistoryId) {
        VideoProgressReq progressReq = new VideoProgressReq();
        progressReq.setFileId(chatHistoryId);

        int maxRetries = 600; // 最多轮询10分钟（每次1秒）
        int retryCount = 0;

        while (retryCount < maxRetries) {
            try {
                VideoProgressResp progressResp = aiService.queryVideoProgress(progressReq);

                if (GenerationStatus.COMPLETED.getCode().equals(progressResp.getStatus())) {
                    // 生成完成
                    if (progressResp.getFileId() == null) {
                        throw new RuntimeException("视频生成完成但fileId为空");
                    }
                    return String.valueOf(progressResp.getFileId());
                } else if (GenerationStatus.FAILED.getCode().equals(progressResp.getStatus())) {
                    // 生成失败
                    String errorMsg = progressResp.getErrorMessage() != null
                            ? progressResp.getErrorMessage()
                            : "未知错误";
                    throw new RuntimeException("视频生成失败: " + errorMsg);
                }

                // 继续等待
                log.debug("视频生成中... status: {}, retryCount: {}", progressResp.getStatus(), retryCount);
                Thread.sleep(1000); // 等待1秒
                retryCount++;

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("视频生成等待被中断", e);
            }
        }

        throw new RuntimeException("视频生成超时，已等待" + maxRetries + "秒");
    }

    /**
     * 从下载URL中解析fileId
     * URL格式: http://{host}/storyai/file/download?fileId={fileId}&fileName={fileName}
     */
    private String extractFileIdFromUrl(String downloadUrl) {
        try {
            Pattern pattern = Pattern.compile("fileId=([^&]+)");
            Matcher matcher = pattern.matcher(downloadUrl);
            if (matcher.find()) {
                String fileId = matcher.group(1);
                // URL解码
                return URLDecoder.decode(fileId, "UTF-8");
            } else {
                throw new RuntimeException("无法从URL中解析fileId: " + downloadUrl);
            }
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException("URL解码失败", e);
        }
    }

    /**
     * 更新AttachmentDO的fileUrl
     */
    private void updateAttachmentFileUrl(String oldFileId, String newFileId) {
        if (oldFileId == null || newFileId == null) {
            log.warn("旧fileId或新fileId为空，跳过更新Attachment - oldFileId: {}, newFileId: {}", oldFileId, newFileId);
            return;
        }

        // 查询旧的Attachment记录
        LambdaQueryWrapper<AttachmentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AttachmentDO::getFileUrl, oldFileId);
        AttachmentDO attachment = attachmentMapper.selectOne(wrapper);

        if (attachment != null) {
            // 更新fileUrl
            attachment.setFileUrl(newFileId);
            attachment.setUpdateTime(LocalDateTime.now());
            attachmentMapper.updateById(attachment);
            log.info("Attachment更新成功 - id: {}, oldFileUrl: {}, newFileUrl: {}",
                    attachment.getId(), oldFileId, newFileId);
        } else {
            log.warn("未找到对应的Attachment记录 - fileUrl: {}", oldFileId);
        }
    }

    /**
     * 提取视频封面
     */
    private String extractVideoCover(String fileId) {
        try {
            log.info("开始提取视频封面 - fileId: {}", fileId);

            // 1. 下载视频文件
            byte[] videoBytes = fileService.downloadFile(fileId);
            log.info("视频下载成功 - size: {} bytes", videoBytes.length);

            // 2. 提取视频首帧
            byte[] coverImageBytes = FFmpegUtil.extractFirstFrameBytes(videoBytes);
            log.info("视频首帧提取成功 - size: {} bytes", coverImageBytes.length);

            // 3. 查询视频附件获取userId
            LambdaQueryWrapper<AttachmentDO> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AttachmentDO::getFileUrl, fileId);
            AttachmentDO attachment = attachmentMapper.selectOne(wrapper);
            String userId = attachment != null ? attachment.getUserId() : "system";

            // 4. 上传封面图片到文件服务
            String coverFileId = fileService.uploadFile(userId, coverImageBytes, AttachmentType.FILE_TYPE_IMAGE);
            log.info("封面上传成功 - coverFileId: {}", coverFileId);

            return coverFileId;

        } catch (Exception e) {
            log.error("提取视频封面失败 - fileId: {}", fileId, e);
            // 封面提取失败不影响主流程，返回null
            return null;
        }
    }
}
