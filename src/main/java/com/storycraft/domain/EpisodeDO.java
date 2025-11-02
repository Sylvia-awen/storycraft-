package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 剧集 DO
 *
 * @author szzj
 * @date 2025/01/02
 */
@Data
@TableName("episode")
public class EpisodeDO {

    /**
     * 剧集ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属系列ID
     */
    @TableField("series_id")
    private Long seriesId;

    /**
     * 集数
     */
    @TableField("episode_number")
    private Integer episodeNumber;

    /**
     * 剧集标题
     */
    @TableField("episode_title")
    private String episodeTitle;

    /**
     * 剧集描述
     */
    @TableField("episode_description")
    private String episodeDescription;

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
