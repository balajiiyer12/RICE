package com.example.RICE.dto;

import com.example.RICE.entity.TaskStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

public record TaskUpdateRequest(
        String title,
        String problem,
        String solution,
        @Min(1) Integer reach,
        @DecimalMin("0.1") Double impact,
        @DecimalMin("0.1") Double confidence,
        @DecimalMin("0.1") Double effort,
        TaskStatus status
) {}
