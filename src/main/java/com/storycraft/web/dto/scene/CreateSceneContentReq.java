package com.storycraft.web.dto.scene;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 新增场景内容（台词/场景语言等）请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSceneContentReq {

    /**
     * 场景ID
     */
    @NotNull(message = "场景ID不能为空")
    private Long sceneId;
    /**
     * 内容类型: 1-场景语言 2-对话 3-背景音乐
     */
    @NotNull(message = "内容类型不能为空")
    private Integer type;
    /**
     * 文本内容
     */
    @NotBlank(message = "文本内容不能为空")
    private String content;

    /**
     * 排序字段（数字越小越靠前）
     */
    private Integer orderNum;

    /**
     * 关联文件ID
     */
    private String fileId;

    /**
     * 开始时间（毫秒）
     */
    private Long startTime;

    /**
     * 结束时间（毫秒）
     */
    private Long endTime;
}
