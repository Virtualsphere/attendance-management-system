package com.virtualsphere.attendance.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** {@code effectiveFrom} null = from today. */
public record OfficeHoursRequest(LocalDate effectiveFrom, @NotNull LocalTime inTime, @NotNull LocalTime outTime,
                                 @Min(0) @Max(240) int graceMinutes, @NotNull List<DayOfWeek> weeklyOffs,
                                 @Min(5) @Max(1800) int repeatSeconds, @NotNull LocalTime dayStartsAt) {
}
