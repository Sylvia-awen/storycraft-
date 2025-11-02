package com.storycraft.web.dto.subtitle;

import lombok.Data;

/**
 * 字幕响应
 *
 * @author szzj
 * @date 2025/01/27
 */
@Data
public class SubtitleResp {
    
    /**
     * 文件ID
     */
    private Long fileId;
    
    /**
     * 字幕内容ID
     */
    private Long subtitleContentId;
    
    /**
     * 分镜ID
     */
    private String storyboardId;
    
    /**
     * 附件名称
     */
    private String attachmentName;
    
    /**
     * 附件路径
     */
    private String attachmentPath;
    
    /**
     * 开始时间(时间轴,毫秒)
     */
    private Long startTime;

    /**
     * 结束时间(时间轴,毫秒)
     */
    private Long endTime;
    
    /**
     * 字幕内容
     */
    private String content;
}