package com.storycraft.common;

/**
 * 生成状态枚举
 * 用于异步任务的状态跟踪
 *
 * @author szzj
 * @date 2025/10/04
 */
public enum GenerationStatus {
    /**
     * 待处理
     */
    PENDING("PENDING", "待处理"),

    /**
     * 处理中
     */
    PROCESSING("PROCESSING", "处理中"),

    /**
     * 已完成
     */
    COMPLETED("COMPLETED", "已完成"),

    /**
     * 失败
     */
    FAILED("FAILED", "失败");

    private final String code;
    private final String description;

    GenerationStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
