package com.storycraft.web.dto.common;

import lombok.Data;

import java.util.List;

/**
 * 排序请求
 *
 * @author szzj
 * @date 2025/10/18
 */
@Data
public class ReorderReq {
    /**
     * ID列表，按顺序重新排序
     */
    private List<Long> ids;
}
