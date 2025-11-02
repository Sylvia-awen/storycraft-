package com.storycraft.web.dto.ai;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GenerateBGMReq {

    /**
     * 场景ID
     */
    @NotNull(message = "系列ID 不能为空")
    private Long seriesId;


    /**
     * 场景ID
     */
    @NotNull(message = "用户ID不能为空")
    private String userId;

    /**
     * 语音风格，如 "news", "chat", "narration"
     */
    private String style;

    /**
     * 用户提示词
     */
    @NotBlank(message = "用户提示词不能为空")
    private String userInput;

    /**
     * 字幕内容ID（subtitle_content表的主键，可选）
     * 如果提供，将从该记录获取时间轴信息
     */
    private Long subtitleContentId;
}
