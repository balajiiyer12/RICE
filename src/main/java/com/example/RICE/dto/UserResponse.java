package com.example.RICE.dto;

import com.example.RICE.entity.Role;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String name,
        String email,
        Role role
) {}