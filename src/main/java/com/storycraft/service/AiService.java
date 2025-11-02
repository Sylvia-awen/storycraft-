package com.storycraft.service;

import com.storycraft.web.dto.ai.*;

import java.util.List;

/**
 * AI服务接口
 * 负责AI生成相关的功能
 *
 * @author szzj
 * @date 2025/10/04
 */
public interface AiService {

    /**
     * 生成图像(文生图)
     *
     * @param req 生成图像请求
     * @return 生成的图像文件ID列表
     */
    List<String> generateImage(GenerateImageReq req);

    /**
     * 图生图
     *
     * @param req 图生图请求
     * @return 生成的图像文件ID列表
     */
    List<String> image2Image(Image2ImageReq req);

    /**
     * 生成视频（异步）
     *
     * @param req 生成视频请求
     * @return 附件ID，用于查询生成进度
     */
    Long generateVideo(GenerateVideoReq req);

    /**
     * 生成背景音乐
     *
     * @param req 生成背景音乐请求
     * @return 生成的音频URL列表
     */
    List<String> generateBGM(GenerateBGMReq req);

    /**
     * 生成演员台词
     *
     * @param req 生成演员台词请求
     * @return 生成的音频URL列表
     */
    List<String> generateActorLines(GenerateActorLinesReq req);

    /**
     * 查询视频生成进度
     *
     * @param req 进度查询请求
     * @return 进度信息
     */
    VideoProgressResp queryVideoProgress(VideoProgressReq req);

    /**
     * 音色设计
     * 根据自然语言描述生成定制音色
     *
     * @param req 音色设计请求
     * @return 音色ID和试听音频
     */
    VoiceDesignResp designVoice(VoiceDesignReq req);

    /**
     * 语音合成（文本转语音）
     * 使用指定音色将文本转换为语音
     *
     * @param req 语音合成请求
     * @return 音频文件ID
     */
    String generateTTS(GenerateTTSReq req);

    /**
     * 批量绑定音色并异步生成配音
     * 为多个台词绑定对应的音色，并异步生成音频
     *
     * @param req 批量绑定音色请求
     * @return 响应信息（包含任务ID）
     */
    BatchBindVoiceResp batchBindVoice(BatchBindVoiceReq req);
}
