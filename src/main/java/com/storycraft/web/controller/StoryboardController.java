package com.storycraft.web.controller;

import com.storycraft.common.Result;
import com.storycraft.service.StoryboardService;
import com.storycraft.web.dto.common.ReorderReq;
import com.storycraft.web.dto.storyboard.CreateSpecialStoryboardReq;
import com.storycraft.web.dto.storyboard.CreateStoryboardReq;
import com.storycraft.web.dto.storyboard.RegenerateStoryboardReq;
import com.storycraft.web.dto.storyboard.StoryboardResp;
import com.storycraft.web.dto.storyboard.UpdateStoryboardReq;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分镜控制器
 *
 * @author szzj
 * @date 2025/10/08
 */
@RestController
@RequestMapping()
@AllArgsConstructor
public class StoryboardController {

    private final StoryboardService storyboardService;

    /**
     * 创建分镜
     */
    @PostMapping("/storyai/storyboard/create")
    public Result<StoryboardResp> createStoryboard(@RequestBody CreateStoryboardReq req) {
        return Result.success(storyboardService.createStoryboard(req));
    }

    /**
     * 创建特殊分镜（问题类型分镜，generateType=3）
     */
    @PostMapping("/storyai/storyboard/special/create")
    public Result<StoryboardResp> createSpecialStoryboard(@RequestBody CreateSpecialStoryboardReq req) {
        return Result.success(storyboardService.createSpecialStoryboard(req));
    }

    /**
     * 更新分镜
     */
    @PutMapping("/storyai/storyboard/update")
    public Result<StoryboardResp> updateStoryboard(@RequestBody UpdateStoryboardReq req) {
        return Result.success(storyboardService.updateStoryboard(req));
    }

    /**
     * 删除分镜
     */
    @DeleteMapping("/storyai/storyboard/{id}")
    public Result<Void> deleteStoryboard(@PathVariable Long id) {
        storyboardService.deleteStoryboard(id);
        return Result.success(null);
    }

    /**
     * 根据场景ID查询分镜列表
     */
    @GetMapping("/storyai/storyboard/list")
    public Result<List<StoryboardResp>> listBySceneId(@RequestParam("sceneId") Long sceneId) {
        return Result.success(storyboardService.listBySceneId(sceneId));
    }

    /**
     * 分镜重新排序
     */
    @PostMapping("/storyai/storyboard/reorder")
    public Result<Void> reorderStoryboard(@RequestBody ReorderReq req) {
        storyboardService.reorderStoryboard(req);
        return Result.success(null);
    }

    /**
     * 重新生成分镜
     */
    @PostMapping("/storyai/storyboard/regenerate")
    public Result<StoryboardResp> regenerateStoryboard(@RequestBody RegenerateStoryboardReq req) {
        return Result.success(storyboardService.regenerateStoryboard(req));
    }
}
