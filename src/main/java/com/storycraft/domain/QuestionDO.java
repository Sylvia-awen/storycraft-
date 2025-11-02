package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

/**
 * 问题数据对象，对应 `question` 表。
 * 用于记录特殊分镜（问题类型）的问题信息。
 */
@Data
@TableName("question")
public class QuestionDO {
    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联的场景ID（一对一关系）
     */
    @TableField("scene_id")
    private Long sceneId;

    /**
     * 问题标题
     */
    @TableField("title")
    private String title;

    /**
     * 选项列表（JSON格式），例如: ["选项A", "选项B", "选项C"]
     */
    @TableField("options")
    private String options;

}