package com.example.RICE.controller;

import com.example.RICE.dto.ExtractRequest;
import com.example.RICE.dto.TaskResponse;
import com.example.RICE.entity.User;
import com.example.RICE.service.ExtractionService;
import com.example.RICE.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TaskController {

    private final ExtractionService extractionService;
    private final TaskService taskService;

    @PostMapping("/extract")
    public ResponseEntity<TaskResponse> extract(
            @Valid @RequestBody ExtractRequest req,
            @AuthenticationPrincipal User currentUser
    ) {
        TaskResponse response = extractionService.extractAndSave(req.rawText(), currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/tasks")
    public ResponseEntity<List<TaskResponse>> getPendingTasks() {
        return ResponseEntity.ok(taskService.getPendingTasks());
    }
}