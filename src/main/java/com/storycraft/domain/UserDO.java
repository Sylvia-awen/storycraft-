package com.storycraft.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户 DO
 *
 * @author szzj
 * @date 2025-10-30
 */
@Data
@TableName("users")
public class UserDO {

    /**
     * 用户ID，主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 用户名，唯一
     */
    @TableField("username")
    private String username;

    /**
     * 密码（明文存储）
     */
    @TableField("password")
    private String password;

    /**
     * 用户积分，默认0
     */
    @TableField("points")
    private Integer points;

    /**
     * 在线状态：0-离线 1-在线
     */
    @TableField("online_status")
    private Integer onlineStatus;

    /**
     * 最后心跳时间，用于判断用户是否在线
     */
    @TableField("heartbeat_time")
    private LocalDateTime heartbeatTime;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
