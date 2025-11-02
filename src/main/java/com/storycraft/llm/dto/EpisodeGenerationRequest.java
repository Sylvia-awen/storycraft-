package com.storycraft.llm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Episode Generation Request DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EpisodeGenerationRequest {

    /**
     * The prompt/instruction for episode generation
     */
    private String prompt;

    /**
     * LLM provider to use (e.g., "deepseek", "gpt", "gemini")
     * If null, uses default provider
     */
    private String provider;

    /**
     * Whether to use streaming response
     */
    private Boolean streaming;

    /**
     * Additional context or requirements
     */
    private String context;
}
