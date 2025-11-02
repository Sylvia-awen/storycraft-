package com.storycraft.dto;

import lombok.Data;

@Data
public class PromptUsageStatsDTO {
    private Long templateId;
    private long usageCount;
}