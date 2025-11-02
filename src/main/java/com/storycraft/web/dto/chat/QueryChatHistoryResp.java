package com.storycraft.web.dto.chat;

import lombok.Data;

import java.util.List;

/**
 * 查询对话历史响应（分页）
 *
 * @author szzj
 * @date 2025/10/12
 */
@Data
public class QueryChatHistoryResp {

    /**
     * 对话历史列表
     */
    private List<ChatHistoryResp> records;

    /**
     * 总记录数
     */
    private Long total;

    /**
     * 当前页码
     */
    private Integer pageNum;

    /**
     * 每页大小
     */
    private Integer pageSize;

    /**
     * 总页数
     */
    private Integer totalPages;
}
