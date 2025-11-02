package com.storycraft.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreatePromptReq {
    private String name;
    private String category;
    private String template;
    private String deepisodeion;
    private List<String> variables;
    private Boolean isActive = true;
}