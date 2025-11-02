package com.storycraft.web.dto.ai;

import lombok.Data;

/**
 * 音色设计响应参数
 *
 * @author szzj
 * @date 2025/10/09
 */
@Data
public class VoiceDesignResp {

    /**
     * 试听音频文件下载URL
     * 音频文件已保存到文件服务
     */
    private String fileUrl;
}
