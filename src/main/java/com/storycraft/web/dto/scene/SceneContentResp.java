package com.storycraft.web.dto.scene;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 场景内容响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SceneContentResp {

    private Long id;

    private Long sceneId;

    private Integer type;

    private String content;

    /**
     * 排序字段（数字越小越靠前）
     */
    private Integer orderNum;

    /**
     * 开始时间（毫秒）
     */
    private Long startTime;

    /**
     * 结束时间（毫秒）
     */
    private Long endTime;

    /**
     * 关联音频ID（配音资源ID）
     */
    private Long audioId;

    /**
     * 音频播放链接
     */
    private String audioUrl;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 文件ID
     */
    private String fileId;

    /**
     * 文件下载地址
     */
    private String fileUrl;
}
