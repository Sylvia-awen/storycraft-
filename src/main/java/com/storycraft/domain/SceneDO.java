package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 场景数据对象,对应数据库表 `scene`
 * 记录剧集的场景内容及顺序
 *
 * @author szzj
 * @date 2025/10/02
 */
@Data
@TableName("scene")
public class SceneDO {

    /**
     * 场景ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属剧集ID
     */
    @TableField("episode_id")
    private Long episodeId;

    /**
     * 场景标题
     */
    @TableField("scene_title")
    private String sceneTitle;

    /**
     * 场景顺序
     */
    @TableField("scene_order")
    private Integer sceneOrder;

    /**
     * 视频附件ID
     */
    @TableField("file_id")
    private String fileId;

    /**
     * 用户ID（性能优化字段，避免JOIN查询）
     */
    @TableField("user_id")
    private String userId;

    /**
     * 图片尺寸 (例如: 1024x1024, 512x512, 1920x1080)
     */
    @TableField("image_size")
    private String imageSize;

    /**
     * 图片比例 (例如: 16:9, 1:1, 4:3)
     */
    @TableField("aspect_ratio")
    private String aspectRatio;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;
}
