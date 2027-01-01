package com.example.RICE.dto;

public record ExtractedTaskDto(
        String title,
        String problem,
        String solution,
        int reach,
        double impact,
        double confidence,
        double effort
) {}