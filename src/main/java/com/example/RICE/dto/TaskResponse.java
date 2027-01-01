package com.example.RICE.dto;

import com.example.RICE.entity.Task;
import com.example.RICE.entity.TaskStatus;

import java.util.UUID;

public record TaskResponse(
        UUID id,
        String title,
        String problem,
        String solution,
        int reach,
        double impact,
        double confidence,
        double effort,
        double score,
        int rank,
        TaskStatus status
) {
    public static TaskResponse from(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getProblem(),
                task.getSolution(),
                task.getReach(),
                task.getImpact(),
                task.getConfidence(),
                task.getEffort(),
                task.getScore(),
                task.getRank(),
                task.getStatus()
        );
    }
}