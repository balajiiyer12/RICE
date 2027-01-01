package com.example.RICE.controller;

import com.example.RICE.dto.ExtractRequest;
import com.example.RICE.dto.TaskResponse;
import com.example.RICE.entity.User;
import com.example.RICE.service.ExtractionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TaskController {

    private final ExtractionService extractionService;

    @PostMapping("/extract")
    public ResponseEntity<TaskResponse> extract(
            @Valid @RequestBody ExtractRequest req,
            @AuthenticationPrincipal User currentUser
    ) {
        TaskResponse response = extractionService.extractAndSave(req.rawText(), currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}