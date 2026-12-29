package com.virtualsphere.attendance.backend.dto;

import com.virtualsphere.attendance.backend.model.Role;
import com.virtualsphere.attendance.backend.model.User;

import java.time.LocalDateTime;

public record UserResponse(Long id, String username, String fullName, Role role, boolean active,
                           LocalDateTime createdAt) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getRole(), u.isActive(),
                u.getCreatedAt());
    }
}
