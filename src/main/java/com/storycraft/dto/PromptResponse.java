package com.storycraft.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class PromptResponse {
    private Long id;
    private String name;
    private String category;
    private String template;
    private String deepisodeion;
    private List<String> variables;
    private Boolean isActive;
    private Integer usageCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}