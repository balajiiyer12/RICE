package com.example.RICE.dto;

import com.example.RICE.entity.TaskStatus;

public record UpdateTaskRequest(
        String title,
        String problem,
        String solution,
        Integer reach,
        Double impact,
        Double confidence,
        Double effort,
        TaskStatus status
) {}