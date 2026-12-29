package com.virtualsphere.attendance.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/** A pass the reader missed. {@code date} is the working day; a time after midnight is placed correctly. */
public record AddPassRequest(@NotNull Long employeeId, @NotNull LocalDate date, @NotNull LocalTime time,
                             @Size(max = 300) String reason) {
}
