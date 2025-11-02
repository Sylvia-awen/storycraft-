package com.storycraft.llm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Episode Generation Response DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EpisodeGenerationResponse {

    /**
     * Generated episode content
     */
    private String content;

    /**
     * LLM provider used
     */
    private String provider;

    /**
     * Whether the response was streamed
     */
    private Boolean streamed;

    /**
     * Error message if generation failed
     */
    private String error;

    /**
     * Success status
     */
    private Boolean success;
}
