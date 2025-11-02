package com.storycraft.web.dto.ai;

import javax.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 音色设计请求参数
 *
 * @author szzj
 * @date 2025/10/09
 */
@Data
public class VoiceDesignReq {

    /**
     * 音色描述（必填）
     * 例如："中年大叔音"、"甜美女声"、"磁性男声"等自然语言描述
     * 注：previewText会自动使用prompt的值
     */
    @NotBlank(message = "音色描述不能为空")
    @NotBlank(message = "音色描述不能为空")
    private String prompt;

    /**
     * 用户ID（可选）
     * 用于记录音色资源的创建者
     */
    @NotBlank(message = "userId不能为空")
    private String userId;
    /**
     * 系列id
     */
    @NotBlank(message = "seriesId不能为空")
    private Long seriesId;


    /**
     * 性别 0 女 1 男
     */
    @NotBlank(message = "seriesId不能为空")
    private int gender;
}
