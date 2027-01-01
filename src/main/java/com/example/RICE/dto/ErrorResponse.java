package com.example.RICE.dto;

public record ErrorResponse(
        int status,
        String error,
        String message
) {}