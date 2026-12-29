package com.virtualsphere.attendance.backend.dto;

import com.virtualsphere.attendance.backend.model.Role;

public record LoginResponse(String token, String username, String fullName, Role role) {
}
