package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 附件数据对象,对应数据库表 `attachment`
 * 统一管理所有类型的附件(音频、视频、图片等)
 *
 * @author szzj
 * @date 2025/10/09
 */
@Data
@TableName("attachment")
public class AttachmentDO {

    /**
     * 附件ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 文件名
     */
    @TableField("file_name")
    private String fileName;

    /**
     * FileService返回的ID/URL
     */
    @TableField("file_url")
    private String fileUrl;

    /**
     * 文件类型: AUDIO/VIDEO/IMAGE
     */
    @TableField("file_type")
    private String fileType;

    /**
     * 文件大小(字节)
     */
    @TableField("file_size")
    private Long fileSize;

    /**
     * 文件扩展名
     */
    @TableField("file_extension")
    private String fileExtension;

    /**
     * MIME类型
     */
    @TableField("mime_type")
    private String mimeType;

    /**
     * 持续时长(毫秒,仅音视频)
     */
    @TableField("duration")
    private Long duration;

    /**
     * 宽度(像素,仅图片/视频)
     */
    @TableField("width")
    private Integer width;

    /**
     * 高度(像素,仅图片/视频)
     */
    @TableField("height")
    private Integer height;

    /**
     * 缩略图URL
     */
    @TableField("thumbnail_url")
    private String thumbnailUrl;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private String userId;

    /**
     * 附件用途: BGM/ACTOR_LINE/STORYBOARD_VIDEO/SUBTITLE/OTHER
     */
    @TableField("attachment_type")
    private String attachmentType;

    /**
     * 排序序号
     */
    @TableField("order_index")
    private Integer orderIndex;

    /**
     * 状态: PENDING/PROCESSING/COMPLETED/FAILED
     */
    @TableField("status")
    private String status;

    /**
     * 错误信息
     */
    @TableField("error_message")
    private String errorMessage;

    /**
     * 来源: USER/AI/SYSTEM
     */
    @TableField("source")
    private String source;

    /**
     * 存储类型: S3/LOCAL/OSS
     */
    @TableField("storage_type")
    private String storageType;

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

    /**
     * 逻辑删除: 0-正常, 1-已删除
     */
    @TableField("deleted")
    private Integer deleted;
}
