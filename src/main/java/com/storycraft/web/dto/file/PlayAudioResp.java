package com.storycraft.web.dto.file;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 播放音频响应参数
 *
 * @author szzj
 * @date 2025/10/10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayAudioResp {

    /**
     * 音频播放地址
     * 为空则表示音频生成中
     */
    private String audioUrl;
}
