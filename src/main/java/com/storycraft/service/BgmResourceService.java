package com.storycraft.service;

import com.storycraft.web.dto.bgm.BgmResourceResp;
import com.storycraft.web.dto.bgm.QueryBgmListReq;

import java.util.List;

/**
 * BGM资源服务接口
 *
 * @author szzj
 * @date 2025/10/10
 */
public interface BgmResourceService {

    /**
     * 创建BGM资源记录（自动解析音频时长）
     *
     * @param userId 用户ID
     * @param seriesId 系列ID
     * @param fileId 文件ID
     * @param prompt 生成提示词
     * @param style 风格
     * @param mood 情绪
     * @param audioBytes 音频字节数组（用于解析时长）
     * @param loopEnabled 是否循环播放
     * @param volume 音量
     * @param fadeIn 淡入时长（秒）
     * @param fadeOut 淡出时长（秒）
     * @param startTime 时间轴开始时间（毫秒，可选）
     * @param endTime 时间轴结束时间（毫秒，可选）
     * @return BGM资源ID
     */
    Long createBgmResource(String userId, Long seriesId, String fileId,
                           String prompt, String style, String mood,
                           byte[] audioBytes, Integer loopEnabled, Double volume,
                           Integer fadeIn, Integer fadeOut, Long startTime, Long endTime);

    /**
     * 查询BGM列表
     *
     * @param req 查询请求
     * @return BGM列表
     */
    List<BgmResourceResp> queryBgmList(QueryBgmListReq req);
}
