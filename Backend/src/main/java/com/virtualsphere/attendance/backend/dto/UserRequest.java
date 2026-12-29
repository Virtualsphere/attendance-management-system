package com.virtualsphere.attendance.backend.dto;

import com.virtualsphere.attendance.backend.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code password} is required when creating; null or blank keeps the current one on update. */
public record UserRequest(@NotBlank @Size(max = 60) String username, String password,
                          @Size(max = 120) String fullName, @NotNull Role role, boolean active) {
}
