package com.storycraft.service;

import com.storycraft.web.dto.common.ReorderReq;
import com.storycraft.web.dto.storyboard.CreateSpecialStoryboardReq;
import com.storycraft.web.dto.storyboard.CreateStoryboardReq;
import com.storycraft.web.dto.storyboard.RegenerateStoryboardReq;
import com.storycraft.web.dto.storyboard.StoryboardResp;
import com.storycraft.web.dto.storyboard.UpdateStoryboardReq;

import java.util.List;

/**
 * 分镜服务接口
 *
 * @author szzj
 * @date 2025/10/08
 */
public interface StoryboardService {
    /**
     * 创建分镜
     *
     * @param req 创建分镜请求
     * @return 分镜响应
     */
    StoryboardResp createStoryboard(CreateStoryboardReq req);

    /**
     * 创建特殊分镜（问题类型分镜，generateType=3）
     *
     * @param req 创建特殊分镜请求
     * @return 分镜响应
     */
    StoryboardResp createSpecialStoryboard(CreateSpecialStoryboardReq req);

    /**
     * 更新分镜
     *
     * @param req 更新分镜请求
     * @return 分镜响应
     */
    StoryboardResp updateStoryboard(UpdateStoryboardReq req);

    /**
     * 删除分镜
     *
     * @param id 分镜ID
     */
    void deleteStoryboard(Long id);

    /**
     * 根据场景ID查询分镜列表
     *
     * @param sceneId 场景ID
     * @return 分镜列表
     */
    List<StoryboardResp> listBySceneId(Long sceneId);

    /**
     * 分镜重新排序
     *
     * @param req 排序请求（按入参顺序重新修改分镜顺序）
     */
    void reorderStoryboard(ReorderReq req);

    /**
     * 重新生成分镜
     * 根据分镜的user_prompt重新生成图片或视频，并替换原有附件
     *
     * @param req 重新生成分镜请求
     * @return 分镜响应
     */
    StoryboardResp regenerateStoryboard(RegenerateStoryboardReq req);
}
