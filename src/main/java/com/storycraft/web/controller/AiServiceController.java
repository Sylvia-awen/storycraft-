package com.storycraft.web.controller;

import com.storycraft.common.Result;
import com.storycraft.service.AiService;
import com.storycraft.service.ChatHistoryService;
import com.storycraft.web.dto.ai.*;
import com.storycraft.web.dto.chat.QueryChatHistoryReq;
import com.storycraft.web.dto.chat.QueryChatHistoryResp;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * AI服务控制器
 * 负责AI生成相关的接口和对话历史管理
 *
 * @author szzj
 * @date 2025/10/04
 */
@Slf4j
@RestController
@RequestMapping()
@AllArgsConstructor
public class AiServiceController {

    private final AiService aiService;
    private final ChatHistoryService chatHistoryService;

    /**
     * 文生图
     * @param req 请求参数
     * @return {@link Result}<{@link List}<{@link String}>> 文件ID列表
     */
    @PostMapping("/storyai/ai/image/generate")
    public Result<List<String>> generateImage(@RequestBody GenerateImageReq req) {
        return Result.success(aiService.generateImage(req));
    }

    /**
     * 图生图
     * @param req 请求参数
     * @return {@link Result}<{@link List}<{@link String}>> 文件ID列表
     */
    @PostMapping("/storyai/ai/image2image")
    public Result<List<String>> image2Image(@RequestBody Image2ImageReq req) {
        return Result.success(aiService.image2Image(req));
    }

    /**
     * 生成视频（异步）
     *
     * @param req 请求参数
     * @return {@link Result}<{@link Long}> 返回文件ID
     */
    @PostMapping("/storyai/ai/video/generate")
    public Result<Long> generateVideo(@RequestBody GenerateVideoReq req) {
        Long fileId = aiService.generateVideo(req);
        return Result.success(fileId);
    }

    /**
     * 查询视频生成进度
     *
     * @param req 请求参数
     * @return {@link Result}<{@link VideoProgressResp}>
     */
    @PostMapping("/storyai/ai/video/progress")
    public Result<VideoProgressResp> queryVideoProgress(@RequestBody VideoProgressReq req) {
        return Result.success(aiService.queryVideoProgress(req));
    }

    /**
     * 生成背景音乐
     *
     * @param req 请求参数
     * @return {@link Result}<{@link List}<{@link String}>>
     */
    @PostMapping("/storyai/ai/bgm/generate")
    public Result<List<String>> generateBGM(@RequestBody GenerateBGMReq req) {
        return Result.success(aiService.generateBGM(req));
    }

//    /**
//     * 生成演员台词
//     *
//     * @param req 请求参数
//     * @return {@link Result}<{@link List}<{@link String}>>
//     */
//    @PostMapping("/storyai/ai/lines/generate")
//    public Result<List<String>> generateActorLines(@RequestBody GenerateActorLinesReq req) {
//        return Result.success(aiService.generateActorLines(req));
//    }

    /**
     * 音色设计
     * 根据自然语言描述生成定制音色
     *
     * @param req 请求参数
     * @return {@link Result}<{@link VoiceDesignResp}> 音色ID和试听音频
     */
    @PostMapping("/storyai/ai/voice/design")
    public Result<VoiceDesignResp> designVoice(@RequestBody VoiceDesignReq req) {
        return Result.success(aiService.designVoice(req));
    }

    /**
     * 语音合成（文本转语音）
     * 使用指定音色将文本转换为语音
     *
     * @param req 请求参数
     * @return {@link Result}<{@link String}> 音频文件ID
     */
    @PostMapping("/storyai/ai/tts/generate")
    public Result<String> generateTTS(@RequestBody GenerateTTSReq req) {
        return Result.success(aiService.generateTTS(req));
    }

    /**
     * 批量绑定音色并异步生成配音
     * 为多个台词绑定对应的音色，并异步生成音频
     *
     * @param req 请求参数，格式: {"bindings": [{"voiceId": xxx, "subtitleId": xxx}]}
     * @return {@link Result}<{@link BatchBindVoiceResp}> 任务信息
     */
    @PostMapping("/storyai/ai/voice/batch-bind")
    public Result<BatchBindVoiceResp> batchBindVoice(@RequestBody BatchBindVoiceReq req) {
        return Result.success(aiService.batchBindVoice(req));
    }

    // ==================== 对话历史管理 ====================

    /**
     * 查询对话历史（分页）
     *
     * @param req 查询请求参数
     * @return 分页对话历史列表
     */
    @PostMapping("/storyai/chat-history/query")
    public Result<QueryChatHistoryResp> queryChatHistory(@Validated @RequestBody QueryChatHistoryReq req) {
        log.info("查询对话历史 - userId: {}, sceneId: {}", req.getSceneId(), req.getChatScene());
        QueryChatHistoryResp resp = chatHistoryService.queryChatHistory(req);
        return Result.success(resp);
    }

}
