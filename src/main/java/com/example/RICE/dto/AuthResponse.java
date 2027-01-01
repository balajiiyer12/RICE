package com.example.RICE.dto;

public record AuthResponse(
        String token,
        UserResponse user
) {}