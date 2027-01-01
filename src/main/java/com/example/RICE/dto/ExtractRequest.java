package com.example.RICE.dto;

import jakarta.validation.constraints.NotBlank;

public record ExtractRequest(
        @NotBlank(message = "Raw text cannot be empty")
        String rawText
) {}