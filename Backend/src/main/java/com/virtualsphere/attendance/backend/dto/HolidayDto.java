package com.virtualsphere.attendance.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record HolidayDto(@NotNull LocalDate date, @NotBlank @Size(max = 100) String name) {
}
