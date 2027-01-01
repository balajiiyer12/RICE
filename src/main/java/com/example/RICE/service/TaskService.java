package com.example.RICE.service;

import com.example.RICE.dto.TaskResponse;
import com.example.RICE.entity.TaskStatus;
import com.example.RICE.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;

    public List<TaskResponse> getPendingTasks() {
        return taskRepository.findByStatusOrderByRankAsc(TaskStatus.PENDING)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }
}