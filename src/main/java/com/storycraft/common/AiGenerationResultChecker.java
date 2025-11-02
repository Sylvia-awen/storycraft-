package com.storycraft.common;

import lombok.extern.slf4j.Slf4j;

/**
 * AI生成结果检查器
 * 用于检查图片、视频等AI生成结果，解析异常场景并返回友好提示
 *
 * @author szzj
 * @date 2025/10/19
 */
@Slf4j
public class AiGenerationResultChecker {

    /**
     * 检查图片生成错误并返回友好提示
     *
     * @param errorCode 错误码
     * @param errorMessage 原始错误信息
     * @return 友好的错误提示
     */
    public static String checkImageGenerationError(String errorCode, String errorMessage) {
        if (errorCode == null || errorCode.isEmpty()) {
            return "图片生成失败: " + errorMessage;
        }

        switch (errorCode) {
            case "OutputImageSensitiveContentDetected":
                log.warn("图片生成失败 - 输出内容敏感: {}", errorMessage);
                return "提示词包含违规词汇，请修改后重试";

            case "InputImageSensitiveContentDetected":
                log.warn("图片生成失败 - 输入图片敏感: {}", errorMessage);
                return "输入图片包含敏感内容，请更换图片后重试";

            case "InvalidPrompt":
                log.warn("图片生成失败 - 提示词无效: {}", errorMessage);
                return "提示词格式不正确，请检查后重试";

            case "ModelNotFound":
                log.error("图片生成失败 - 模型不存在: {}", errorMessage);
                return "指定的模型不存在，请联系管理员";

            case "QuotaExceeded":
                log.warn("图片生成失败 - 配额超限: {}", errorMessage);
                return "配额已用尽，请稍后重试";

            case "RateLimitExceeded":
                log.warn("图片生成失败 - 频率超限: {}", errorMessage);
                return "请求过于频繁，请稍后重试";

            case "InvalidParameter":
                log.warn("图片生成失败 - 参数无效: {}", errorMessage);
                return "请求参数不正确，请检查后重试";

            case "InternalError":
                log.error("图片生成失败 - 内部错误: {}", errorMessage);
                return "服务内部错误，请稍后重试";

            default:
                log.warn("未知的图片生成错误码: {}, 原始信息: {}", errorCode, errorMessage);
                return "图片生成失败，请稍后重试";
        }
    }

    /**
     * 检查视频生成错误并返回友好提示
     *
     * @param errorCode 错误码
     * @param errorMessage 原始错误信息
     * @return 友好的错误提示
     */
    public static String checkVideoGenerationError(String errorCode, String errorMessage) {
        if (errorCode == null || errorCode.isEmpty()) {
            return "视频生成失败: " + errorMessage;
        }

        switch (errorCode) {
            case "OutputVideoSensitiveContentDetected":
                log.warn("视频生成失败 - 输出内容敏感: {}", errorMessage);
                return "提示词包含违规词汇，请修改后重试";

            case "InputImageSensitiveContentDetected":
                log.warn("视频生成失败 - 输入图片敏感: {}", errorMessage);
                return "输入图片包含敏感内容，请更换图片后重试";

            case "InputVideoSensitiveContentDetected":
                log.warn("视频生成失败 - 输入视频敏感: {}", errorMessage);
                return "输入视频包含敏感内容，请更换视频后重试";

            case "InvalidPrompt":
                log.warn("视频生成失败 - 提示词无效: {}", errorMessage);
                return "提示词格式不正确，请检查后重试";

            case "ModelNotFound":
                log.error("视频生成失败 - 模型不存在: {}", errorMessage);
                return "指定的模型不存在，请联系管理员";

            case "QuotaExceeded":
                log.warn("视频生成失败 - 配额超限: {}", errorMessage);
                return "配额已用尽，请稍后重试";

            case "RateLimitExceeded":
                log.warn("视频生成失败 - 频率超限: {}", errorMessage);
                return "请求过于频繁，请稍后重试";

            case "InvalidParameter":
                log.warn("视频生成失败 - 参数无效: {}", errorMessage);
                return "请求参数不正确，请检查后重试";

            case "InternalError":
                log.error("视频生成失败 - 内部错误: {}", errorMessage);
                return "服务内部错误，请稍后重试";

            default:
                log.warn("未知的视频生成错误码: {}, 原始信息: {}", errorCode, errorMessage);
                return "视频生成失败，请稍后重试";
        }
    }

    /**
     * 检查音频生成错误并返回友好提示
     *
     * @param errorCode 错误码
     * @param errorMessage 原始错误信息
     * @return 友好的错误提示
     */
    public static String checkAudioGenerationError(String errorCode, String errorMessage) {
        if (errorCode == null || errorCode.isEmpty()) {
            return "音频生成失败: " + errorMessage;
        }

        switch (errorCode) {
            case "OutputAudioSensitiveContentDetected":
                log.warn("音频生成失败 - 输出内容敏感: {}", errorMessage);
                return "文本内容包含违规词汇，请修改后重试";

            case "InvalidText":
                log.warn("音频生成失败 - 文本无效: {}", errorMessage);
                return "文本格式不正确，请检查后重试";

            case "ModelNotFound":
                log.error("音频生成失败 - 模型不存在: {}", errorMessage);
                return "指定的模型不存在，请联系管理员";

            case "QuotaExceeded":
                log.warn("音频生成失败 - 配额超限: {}", errorMessage);
                return "配额已用尽，请稍后重试";

            case "RateLimitExceeded":
                log.warn("音频生成失败 - 频率超限: {}", errorMessage);
                return "请求过于频繁，请稍后重试";

            case "InvalidParameter":
                log.warn("音频生成失败 - 参数无效: {}", errorMessage);
                return "请求参数不正确，请检查后重试";

            case "InternalError":
                log.error("音频生成失败 - 内部错误: {}", errorMessage);
                return "服务内部错误，请稍后重试";

            default:
                log.warn("未知的音频生成错误码: {}, 原始信息: {}", errorCode, errorMessage);
                return "音频生成失败，请稍后重试";
        }
    }
}
