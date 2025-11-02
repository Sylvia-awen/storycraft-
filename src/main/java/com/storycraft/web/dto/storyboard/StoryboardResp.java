package com.storycraft.web.dto.storyboard;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分镜响应
 *
 * @author szzj
 * @date 2025/10/08
 */
@Data
public class StoryboardResp {
    /**
     * 分镜ID
     */
    private Long id;

    /**
     * 所属场景ID
     */
    private Long sceneId;

    /**
     * 分镜名称
     */
    private String storyboardName;

    /**
     * 分镜顺序
     */
    private Integer storyboardOrder;

    /**
     * 生成类型: 1-图片, 2-视频
     */
    private Integer generateType;

    /**
     * 模型名称
     */
    private String modelName;

    /**
     * 用户提示词
     */
    private String userPrompt;

    /**
     * 开始时间(时间轴,毫秒)
     */
    private Long startTime;

    /**
     * 结束时间(时间轴,毫秒)
     */
    private Long endTime;

    /**
     * 文件ID
     */
    private String fileId;

    /**
     * 文件下载URL
     */
    private String fileUrl;

    /**
     * 封面文件ID(视频首帧)
     */
    private String coverFileId;

    /**
     * 封面文件下载URL
     */
    private String coverFileUrl;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
