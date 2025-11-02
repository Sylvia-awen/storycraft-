package com.storycraft.web.controller;

import com.storycraft.common.Result;
import com.storycraft.domain.SceneDO;
import com.storycraft.service.EpisodeService;
import com.storycraft.web.dto.common.PageResp;
import com.storycraft.web.dto.common.ReorderReq;
import com.storycraft.web.dto.scene.CreateSceneContentReq;
import com.storycraft.web.dto.scene.SceneContentResp;
import com.storycraft.web.dto.scene.UpdateSceneContentReq;
import com.storycraft.web.dto.scene.UpdateSceneTitleReq;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 场景控制器
 *
 * @author szzj
 * @date 2025/01/02
 */
@RestController
@RequestMapping()
@AllArgsConstructor
public class SceneController {

    private final EpisodeService episodeService;

    /**
     * 查询场景内容（支持分页）
     *
     * @param sceneId 场景ID
     * @param type 内容类型列表
     * @param pageNum 页码（可选，不传则返回所有数据）
     * @param pageSize 每页大小（可选，默认10）
     * @return 如果提供了pageNum则返回分页数据，否则返回所有数据
     */
    @GetMapping("/storyai/scene/content")
    public Result<?> getSceneContents(
            @RequestParam("sceneId") Long sceneId,
            @RequestParam("type") List<String> type,
            @RequestParam(value = "pageNum", required = false) Integer pageNum,
            @RequestParam(value = "pageSize", required = false) Integer pageSize) {

        // 如果提供了pageNum参数，则返回分页数据
        if (pageNum != null) {
            PageResp<SceneContentResp> pageResp = episodeService.getSceneContentsPage(sceneId, type, pageNum, pageSize);
            return Result.success(pageResp);
        }

        // 否则返回所有数据（保持向后兼容）
        List<SceneContentResp> list = episodeService.getSceneContents(sceneId, type);
        return Result.success(list);
    }

    /**
     * 新增场景内容
     */
    @PostMapping("/storyai/scene/content")
    public Result<SceneContentResp> addSceneContent(@RequestBody CreateSceneContentReq req) {
        return Result.success(episodeService.addSceneContent(req));
    }

    /**
     * 修改场景内容
     */
    @PutMapping("/storyai/scene/content")
    public Result<SceneContentResp> updateSceneContent(@RequestBody UpdateSceneContentReq req) {
        return Result.success(episodeService.updateSceneContent(req));
    }

    /**
     * 删除场景内容
     */
    @DeleteMapping("/storyai/scene/content/{contentId}")
    public Result<Void> deleteSceneContent(@PathVariable Long contentId) {
        episodeService.deleteSceneContent(contentId);
        return Result.success(null);
    }

    /**
     * 修改场景标题
     */
    @PutMapping("/storyai/scene")
    public Result<SceneDO> updateSceneTitle(@RequestBody UpdateSceneTitleReq req) {
        return Result.success(episodeService.updateSceneTitle(req));
    }

    /**
     * 场景内容重新排序
     */
    @PostMapping("/storyai/scene/content/reorder")
    public Result<Void> reorderSceneContent(@RequestBody ReorderReq req) {
        episodeService.reorderSceneContent(req);
        return Result.success(null);
    }
}
