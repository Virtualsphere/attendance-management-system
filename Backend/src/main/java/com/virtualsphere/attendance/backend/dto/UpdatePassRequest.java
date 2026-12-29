package com.virtualsphere.attendance.backend.dto;

import jakarta.validation.constraints.Size;

/** Null fields stay unchanged; an empty reason clears it. */
public record UpdatePassRequest(@Size(max = 300) String reason, Boolean ignored) {
}
