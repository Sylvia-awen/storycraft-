package com.storycraft.web.controller;

import com.storycraft.common.Result;
import com.storycraft.domain.SeriesDO;
import com.storycraft.dto.SeriesDetailDTO;
import com.storycraft.service.SeriesService;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncReq;
import com.storycraft.web.dto.episode.CreateEpisodeAsyncResp;
import com.storycraft.web.dto.series.SeriesDetailSimpleResp;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 剧本管理
 * @author szzj
 * @date 2025/01/02
 */
@RestController
@RequestMapping()
@AllArgsConstructor
public class SeriesController {

    private final SeriesService seriesService;

    /**
     * 创建剧本
     */
    @PostMapping("/storyai/series/create")
    public Result<CreateEpisodeAsyncResp> createSeries(
            @RequestHeader("X-Prompt-Manager-Token") String token,
            @RequestBody CreateEpisodeAsyncReq req) {
        CreateEpisodeAsyncResp response = seriesService.createSeriesAsync(req, token);
        return Result.success(response);
    }

    /**
     * 查询剧本详情（简化版）
     * 只返回系列内容和场景列表（场景ID、名称、视频预览地址）
     *
     * @param seriesId 系列ID（可选，如果为空则使用userId查询最新系列）
     * @param userId 用户ID（当seriesId为空时必填）
     * @return 系列详情
     */
    @GetMapping("/storyai/series/detail")
    public Result<SeriesDetailSimpleResp> getSeriesDetail(
            @RequestParam(required = false) Long seriesId,
            @RequestParam(required = false) String userId) {
        SeriesDetailSimpleResp resp = seriesService.getSeriesDetailSimple(seriesId, userId);
        return Result.success(resp);
    }

}
