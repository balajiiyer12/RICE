package com.example.RICE.dto;

import com.example.RICE.entity.Role;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role
) {}