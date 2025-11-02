package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分镜数据对象，对应 `storyboard` 表。
 * 用于记录剧集下的分镜名称与顺序等信息。
 */
@Data
@TableName("storyboard")
public class StoryboardDO {
    /**
     * 分镜ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    /**
     * 所属场景ID
     */
    @TableField("scene_id")
    private Long sceneId;
    /**
     * 分镜名称
     */
    @TableField("storyboard_name")
    private String storyboardName;
    /**
     * 分镜顺序
     */
    @TableField("storyboard_order")
    private Integer storyboardOrder;
    /**
     * 生成类型: 1-图片, 2-视频 3-问题
     */
    @TableField("generate_type")
    private Integer generateType;
    /**
     * 模型名称
     */
    @TableField("model_name")
    private String modelName;
    /**
     * 用户提示词
     */
    @TableField("user_prompt")
    private String userPrompt;
    /**
     * 开始时间(时间轴,毫秒)
     */
    @TableField("start_time")
    private Long startTime;
    /**
     * 结束时间(时间轴,毫秒)
     */
    @TableField("end_time")
    private Long endTime;
    /**
     * 附件ID
     */
    @TableField("file_id")
    private String fileId;
    /**
     * 封面文件ID(视频首帧)
     */
    @TableField("cover_file_id")
    private String coverFileId;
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