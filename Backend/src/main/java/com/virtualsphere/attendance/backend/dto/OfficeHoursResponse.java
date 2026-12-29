package com.virtualsphere.attendance.backend.dto;

import com.virtualsphere.attendance.backend.model.OfficeHours;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record OfficeHoursResponse(LocalDate effectiveFrom, LocalTime inTime, LocalTime outTime, int graceMinutes,
                                  List<String> weeklyOffs, int repeatSeconds, LocalTime dayStartsAt) {
    public static OfficeHoursResponse from(OfficeHours h) {
        return new OfficeHoursResponse(h.getEffectiveFrom(), h.getInTime(), h.getOutTime(), h.getGraceMinutes(),
                h.weeklyOffDays().stream().sorted().map(Enum::name).toList(), h.getRepeatSeconds(), h.getDayStartsAt());
    }
}
