package com.storycraft.dto;

import lombok.Data;

@Data
public class EpisodeCreateReq {
    private String userInput;
    private String userId;
    private String prompt;
}