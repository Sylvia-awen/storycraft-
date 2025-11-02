package com.storycraft.common;

/**
 * 附件类型常量
 *
 * @author szzj
 * @date 2025/10/09
 */
public class AttachmentType {

    /**
     * 文件类型
     */
    public static final String FILE_TYPE_AUDIO = "AUDIO";
    public static final String FILE_TYPE_VIDEO = "VIDEO";
    public static final String FILE_TYPE_IMAGE = "IMAGE";

    /**
     * 附件用途类型
     */
    public static final String TYPE_BGM = "BGM";                          // 背景音乐
    public static final String TYPE_ACTOR_LINE = "ACTOR_LINE";            // 演员台词
    public static final String TYPE_STORYBOARD_VIDEO = "STORYBOARD_VIDEO"; // 分镜视频
    public static final String TYPE_STORYBOARD_IMAGE = "STORYBOARD_IMAGE"; // 分镜图片
    public static final String TYPE_SUBTITLE = "SUBTITLE";                // 字幕
    public static final String TYPE_OTHER = "OTHER";                      // 其他

    /**
     * 附件来源
     */
    public static final String SOURCE_USER = "USER";      // 用户上传
    public static final String SOURCE_AI = "AI";          // AI生成
    public static final String SOURCE_SYSTEM = "SYSTEM";  // 系统生成

    /**
     * 存储类型
     */
    public static final String STORAGE_S3 = "S3";
    public static final String STORAGE_LOCAL = "LOCAL";
    public static final String STORAGE_OSS = "OSS";
    public static final String STORAGE_COS = "COS";  // 腾讯云 COS
}
