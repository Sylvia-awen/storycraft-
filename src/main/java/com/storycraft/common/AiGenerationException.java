package com.storycraft.common;

import lombok.Getter;

/**
 * AI生成异常
 * 用于封装图片、视频、音频等AI生成过程中的异常信息
 *
 * @author szzj
 * @date 2025/10/19
 */
@Getter
public class AiGenerationException extends RuntimeException {

    /**
     * 错误码
     */
    private final String errorCode;

    /**
     * 友好的错误提示（用于展示给用户）
     */
    private final String userMessage;

    /**
     * 原始错误信息（用于日志记录）
     */
    private final String originalMessage;

    /**
     * 生成类型（image/video/audio）
     */
    private final String generationType;

    /**
     * 构造函数
     *
     * @param errorCode 错误码
     * @param originalMessage 原始错误信息
     * @param generationType 生成类型
     */
    public AiGenerationException(String errorCode, String originalMessage, String generationType) {
        super(originalMessage);
        this.errorCode = errorCode;
        this.originalMessage = originalMessage;
        this.generationType = generationType;

        // 根据生成类型选择对应的检查器
        if ("image".equalsIgnoreCase(generationType)) {
            this.userMessage = AiGenerationResultChecker.checkImageGenerationError(errorCode, originalMessage);
        } else if ("video".equalsIgnoreCase(generationType)) {
            this.userMessage = AiGenerationResultChecker.checkVideoGenerationError(errorCode, originalMessage);
        } else if ("audio".equalsIgnoreCase(generationType)) {
            this.userMessage = AiGenerationResultChecker.checkAudioGenerationError(errorCode, originalMessage);
        } else {
            this.userMessage = "生成失败: " + originalMessage;
        }
    }

    /**
     * 构造函数（带cause）
     *
     * @param errorCode 错误码
     * @param originalMessage 原始错误信息
     * @param generationType 生成类型
     * @param cause 原始异常
     */
    public AiGenerationException(String errorCode, String originalMessage, String generationType, Throwable cause) {
        super(originalMessage, cause);
        this.errorCode = errorCode;
        this.originalMessage = originalMessage;
        this.generationType = generationType;

        // 根据生成类型选择对应的检查器
        if ("image".equalsIgnoreCase(generationType)) {
            this.userMessage = AiGenerationResultChecker.checkImageGenerationError(errorCode, originalMessage);
        } else if ("video".equalsIgnoreCase(generationType)) {
            this.userMessage = AiGenerationResultChecker.checkVideoGenerationError(errorCode, originalMessage);
        } else if ("audio".equalsIgnoreCase(generationType)) {
            this.userMessage = AiGenerationResultChecker.checkAudioGenerationError(errorCode, originalMessage);
        } else {
            this.userMessage = "生成失败: " + originalMessage;
        }
    }

    /**
     * 创建图片生成异常
     */
    public static AiGenerationException forImage(String errorCode, String originalMessage) {
        return new AiGenerationException(errorCode, originalMessage, "image");
    }

    /**
     * 创建图片生成异常（带cause）
     */
    public static AiGenerationException forImage(String errorCode, String originalMessage, Throwable cause) {
        return new AiGenerationException(errorCode, originalMessage, "image", cause);
    }

    /**
     * 创建视频生成异常
     */
    public static AiGenerationException forVideo(String errorCode, String originalMessage) {
        return new AiGenerationException(errorCode, originalMessage, "video");
    }

    /**
     * 创建视频生成异常（带cause）
     */
    public static AiGenerationException forVideo(String errorCode, String originalMessage, Throwable cause) {
        return new AiGenerationException(errorCode, originalMessage, "video", cause);
    }

    /**
     * 创建音频生成异常
     */
    public static AiGenerationException forAudio(String errorCode, String originalMessage) {
        return new AiGenerationException(errorCode, originalMessage, "audio");
    }

    /**
     * 创建音频生成异常（带cause）
     */
    public static AiGenerationException forAudio(String errorCode, String originalMessage, Throwable cause) {
        return new AiGenerationException(errorCode, originalMessage, "audio", cause);
    }
}
