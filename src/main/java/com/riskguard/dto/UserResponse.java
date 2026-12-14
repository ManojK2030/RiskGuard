package com.riskguard.dto;

import com.riskguard.entity.User;

import java.time.LocalDateTime;

public record UserResponse(Long id, String username, String email, User.Role role, LocalDateTime createdAt) {

    public static UserResponse fromEntity(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }
}
