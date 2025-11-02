package com.storycraft.service;

import com.storycraft.domain.SeriesDO;
import com.storycraft.dto.SeriesDetailDTO;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncReq;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncResp;
import com.storycraft.web.dto.series.SeriesDetailSimpleResp;

/**
 * 系列服务接口（MVC架构）
 *
 * @author szzj
 * @date 2025/01/02
 */
public interface SeriesService {

    /**
     * 异步创建系列（包含剧集和场景生成）
     *
     * @param req 创建请求
     * @param token Prompt Manager Token
     * @return 创建响应（包含系列ID和剧集ID）
     */
    CreateEpisodeAsyncResp createSeriesAsync(CreateEpisodeAsyncReq req, String token);

    /**
     * 创建系列
     *
     * @param seriesDO 系列DO对象
     * @return 系列ID
     */
    Long createSeries(SeriesDO seriesDO);

    /**
     * 查询系列详情，可选择是否包含剧集与场景
     *
     * @param seriesId 系列ID
     * @param includeEpisodes 是否包含剧集与场景
     * @return 系列详情DTO
     */
    SeriesDetailDTO getSeriesDetail(Long seriesId, boolean includeEpisodes);

    /**
     * 查询用户最新的系列
     *
     * @param userId 用户ID
     * @return 最新系列DO对象
     */
    SeriesDO getLatestSeriesByUserId(String userId);

    /**
     * 删除系列 (级联删除所有剧集和场景)
     *
     * @param seriesId 系列ID
     */
    void deleteSeries(Long seriesId);

    /**
     * 查询剧本详情（简化版）
     * 只返回系列内容和场景列表（场景ID、名称、视频预览地址）
     *
     * @param seriesId 系列ID（可选，如果为空则使用userId查询最新系列）
     * @param userId 用户ID（当seriesId为空时必填）
     * @return 剧本详情简化响应
     */
    SeriesDetailSimpleResp getSeriesDetailSimple(Long seriesId, String userId);
}
